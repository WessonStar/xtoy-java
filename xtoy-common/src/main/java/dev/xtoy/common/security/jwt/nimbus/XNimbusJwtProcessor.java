package dev.xtoy.common.security.jwt.nimbus;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.crypto.ECDSASigner;
import com.nimbusds.jose.crypto.ECDSAVerifier;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import dev.xtoy.common.security.jwt.XJwtAlgorithm;
import dev.xtoy.common.security.jwt.XJwtClaims;
import dev.xtoy.common.security.jwt.XJwtException;
import dev.xtoy.common.security.jwt.XJwtHeader;
import dev.xtoy.common.security.jwt.XJwtKey;
import dev.xtoy.common.security.jwt.XJwtKeyResolver;
import dev.xtoy.common.security.jwt.XJwtProcessor;
import dev.xtoy.common.security.jwt.XJwtVerificationException;
import dev.xtoy.common.security.jwt.XJwtVerificationException.Reason;
import dev.xtoy.common.security.jwt.XJwtVerificationPolicy;
import java.security.Key;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.interfaces.RSAPublicKey;
import java.text.ParseException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import javax.crypto.SecretKey;

/**
 * 基于 Nimbus JOSE+JWT 的 {@link XJwtProcessor} 默认实现。线程安全。
 */
public final class XNimbusJwtProcessor implements XJwtProcessor {

    private static final Set<String> REGISTERED_NAMES = Set.of("iss", "sub", "aud", "exp", "nbf", "iat", "jti");

    private final XJwtKeyResolver keyResolver;
    private final XJwtAlgorithm defaultAlgorithm;
    private final XJwtVerificationPolicy defaultPolicy;
    private final Clock clock;

    private XNimbusJwtProcessor(Builder builder) {
        this.keyResolver = builder.keyResolver;
        this.defaultAlgorithm = builder.defaultAlgorithm;
        this.defaultPolicy = builder.defaultPolicy;
        this.clock = builder.clock;
    }

    public static Builder builder(XJwtKeyResolver keyResolver) {
        return new Builder(keyResolver);
    }

    @Override
    public String sign(XJwtClaims claims) {
        XJwtAlgorithm algorithm = defaultAlgorithm;
        if (algorithm == null) {
            throw new XJwtException("default algorithm is not configured");
        }
        return sign(new XJwtHeader(algorithm, null), claims);
    }

    @Override
    public String sign(XJwtHeader header, XJwtClaims claims) {
        Objects.requireNonNull(header, "header");
        Objects.requireNonNull(claims, "claims");
        XJwtAlgorithm algorithm = header.algorithm();
        XJwtKey key = keyResolver.signingKey(algorithm, header.keyId());
        if (key == null) {
            throw new XJwtException("no signing key for algorithm " + algorithm + " and kid " + header.keyId());
        }
        JWSHeader jwsHeader = new JWSHeader.Builder(toJwsAlgorithm(algorithm))
                .type(new JOSEObjectType(header.type()))
                .keyID(header.keyId())
                .build();
        SignedJWT jwt = new SignedJWT(jwsHeader, toClaimsSet(claims));
        try {
            jwt.sign(signer(algorithm, key.material()));
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new XJwtException("failed to sign jwt with " + algorithm, e);
        }
    }

    @Override
    public XJwtClaims verify(String token) {
        if (defaultPolicy == null) {
            throw new XJwtException("default verification policy is not configured");
        }
        return verify(token, defaultPolicy);
    }

    @Override
    public XJwtClaims verify(String token, XJwtVerificationPolicy policy) {
        Objects.requireNonNull(policy, "policy");
        SignedJWT jwt = parse(token);
        JWSHeader header = jwt.getHeader();
        XJwtAlgorithm algorithm = toJwtAlgorithm(header.getAlgorithm());
        if (!policy.allowedAlgorithms().contains(algorithm)) {
            throw new XJwtVerificationException(Reason.UNSUPPORTED_ALGORITHM,
                    "algorithm " + algorithm + " is not allowed");
        }
        List<XJwtKey> candidates = keyResolver.verificationKeys(algorithm, header.getKeyID());
        if (candidates == null || candidates.isEmpty()) {
            throw new XJwtVerificationException(Reason.KEY_NOT_FOUND,
                    "no verification key for algorithm " + algorithm + " and kid " + header.getKeyID());
        }
        if (!verifySignature(jwt, algorithm, candidates)) {
            throw new XJwtVerificationException(Reason.INVALID_SIGNATURE, "jwt signature verification failed");
        }

        JWTClaimsSet claimsSet;
        try {
            claimsSet = jwt.getJWTClaimsSet();
        } catch (ParseException e) {
            throw new XJwtVerificationException(Reason.MALFORMED, "invalid jwt claims: " + e.getMessage(), e);
        }
        checkTime(claimsSet, policy.clockSkew());
        checkRegisteredClaims(claimsSet, policy);
        return toJwtClaims(claimsSet);
    }

    @Override
    public XJwtHeader peekHeader(String token) {
        SignedJWT jwt = parse(token);
        JWSHeader header = jwt.getHeader();
        XJwtAlgorithm algorithm = toJwtAlgorithm(header.getAlgorithm());
        JOSEObjectType type = header.getType();
        return new XJwtHeader(algorithm, header.getKeyID(), type == null ? null : type.getType());
    }

    private static SignedJWT parse(String token) {
        if (token == null || token.isBlank()) {
            throw new XJwtVerificationException(Reason.MALFORMED, "jwt token is blank");
        }
        try {
            return SignedJWT.parse(token);
        } catch (ParseException e) {
            throw new XJwtVerificationException(Reason.MALFORMED, "malformed jwt: " + e.getMessage(), e);
        }
    }

    private static boolean verifySignature(SignedJWT jwt, XJwtAlgorithm algorithm, List<XJwtKey> candidates) {
        for (XJwtKey key : candidates) {
            if (key.algorithm() != algorithm) {
                continue;
            }
            try {
                if (jwt.verify(verifier(algorithm, key.material()))) {
                    return true;
                }
            } catch (JOSEException e) {
                // 该候选密钥类型或长度不适用，继续尝试下一个
            }
        }
        return false;
    }

    private void checkTime(JWTClaimsSet claimsSet, Duration clockSkew) {
        Instant now = Instant.now(clock);
        Date expiration = claimsSet.getExpirationTime();
        if (expiration == null) {
            throw new XJwtVerificationException(Reason.MISSING_CLAIM, "exp claim is missing");
        }
        if (now.isAfter(expiration.toInstant().plus(clockSkew))) {
            throw new XJwtVerificationException(Reason.EXPIRED, "jwt expired at " + expiration.toInstant());
        }
        Date notBefore = claimsSet.getNotBeforeTime();
        if (notBefore != null && now.plus(clockSkew).isBefore(notBefore.toInstant())) {
            throw new XJwtVerificationException(Reason.NOT_YET_VALID, "jwt not valid before " + notBefore.toInstant());
        }
    }

    private static void checkRegisteredClaims(JWTClaimsSet claimsSet, XJwtVerificationPolicy policy) {
        if (claimsSet.getSubject() == null) {
            throw new XJwtVerificationException(Reason.MISSING_CLAIM, "sub claim is missing");
        }
        if (policy.expectedIssuer() != null && !policy.expectedIssuer().equals(claimsSet.getIssuer())) {
            throw new XJwtVerificationException(Reason.ISSUER_MISMATCH,
                    "jwt issuer " + claimsSet.getIssuer() + " does not match " + policy.expectedIssuer());
        }
        if (policy.expectedAudience() != null) {
            List<String> audience = claimsSet.getAudience();
            if (audience == null || !audience.contains(policy.expectedAudience())) {
                throw new XJwtVerificationException(Reason.AUDIENCE_MISMATCH,
                        "jwt audience " + audience + " does not contain " + policy.expectedAudience());
            }
        }
    }

    private static JWTClaimsSet toClaimsSet(XJwtClaims claims) {
        JWTClaimsSet.Builder builder = new JWTClaimsSet.Builder()
                .subject(claims.subject())
                .expirationTime(Date.from(claims.expiresAt()));
        if (claims.issuer() != null) {
            builder.issuer(claims.issuer());
        }
        if (!claims.audience().isEmpty()) {
            builder.audience(claims.audience());
        }
        if (claims.issuedAt() != null) {
            builder.issueTime(Date.from(claims.issuedAt()));
        }
        if (claims.notBefore() != null) {
            builder.notBeforeTime(Date.from(claims.notBefore()));
        }
        if (claims.jwtId() != null) {
            builder.jwtID(claims.jwtId());
        }
        claims.custom().forEach(builder::claim);
        return builder.build();
    }

    private static XJwtClaims toJwtClaims(JWTClaimsSet claimsSet) {
        Map<String, Object> custom = new LinkedHashMap<>();
        claimsSet.getClaims().forEach((name, value) -> {
            if (!REGISTERED_NAMES.contains(name)) {
                custom.put(name, value);
            }
        });
        List<String> audience = claimsSet.getAudience();
        return XJwtClaims.builder()
                .issuer(claimsSet.getIssuer())
                .subject(claimsSet.getSubject())
                .audience(audience == null ? List.of() : audience)
                .issuedAt(toInstant(claimsSet.getIssueTime()))
                .expiresAt(toInstant(claimsSet.getExpirationTime()))
                .notBefore(toInstant(claimsSet.getNotBeforeTime()))
                .jwtId(claimsSet.getJWTID())
                .custom(custom)
                .build();
    }

    private static Instant toInstant(Date date) {
        return date == null ? null : date.toInstant();
    }

    private static JWSAlgorithm toJwsAlgorithm(XJwtAlgorithm algorithm) {
        return JWSAlgorithm.parse(algorithm.name());
    }

    private static XJwtAlgorithm toJwtAlgorithm(JWSAlgorithm algorithm) {
        try {
            return XJwtAlgorithm.valueOf(algorithm.getName());
        } catch (IllegalArgumentException e) {
            throw new XJwtVerificationException(Reason.UNSUPPORTED_ALGORITHM,
                    "unsupported jwt algorithm: " + algorithm.getName(), e);
        }
    }

    private static JWSSigner signer(XJwtAlgorithm algorithm, Key material) throws JOSEException {
        return switch (algorithm) {
            case HS256, HS384, HS512 -> new MACSigner(secretKey(algorithm, material));
            case RS256, RS384, RS512, PS256, PS384, PS512 -> new RSASSASigner(privateKey(algorithm, material));
            case ES256, ES384, ES512 -> new ECDSASigner(ecPrivateKey(algorithm, material));
            case EdDSA -> new XJdkEdDsaSigner(privateKey(algorithm, material));
        };
    }

    private static JWSVerifier verifier(XJwtAlgorithm algorithm, Key material) throws JOSEException {
        return switch (algorithm) {
            case HS256, HS384, HS512 -> new MACVerifier(secretKey(algorithm, material));
            case RS256, RS384, RS512, PS256, PS384, PS512 -> new RSASSAVerifier(rsaPublicKey(algorithm, material));
            case ES256, ES384, ES512 -> new ECDSAVerifier(ecPublicKey(algorithm, material));
            case EdDSA -> new XJdkEdDsaVerifier(publicKey(algorithm, material));
        };
    }

    private static SecretKey secretKey(XJwtAlgorithm algorithm, Key material) {
        if (material instanceof SecretKey secretKey) {
            return secretKey;
        }
        throw new XJwtException(algorithm + " requires a SecretKey but got " + material.getClass().getName());
    }

    private static PrivateKey privateKey(XJwtAlgorithm algorithm, Key material) {
        if (material instanceof PrivateKey privateKey) {
            return privateKey;
        }
        throw new XJwtException(algorithm + " requires a PrivateKey but got " + material.getClass().getName());
    }

    private static PublicKey publicKey(XJwtAlgorithm algorithm, Key material) {
        if (material instanceof PublicKey publicKey) {
            return publicKey;
        }
        throw new XJwtException(algorithm + " requires a PublicKey but got " + material.getClass().getName());
    }

    private static RSAPublicKey rsaPublicKey(XJwtAlgorithm algorithm, Key material) {
        if (material instanceof RSAPublicKey publicKey) {
            return publicKey;
        }
        throw new XJwtException(algorithm + " requires an RSAPublicKey but got " + material.getClass().getName());
    }

    private static ECPublicKey ecPublicKey(XJwtAlgorithm algorithm, Key material) {
        if (material instanceof ECPublicKey publicKey) {
            return publicKey;
        }
        throw new XJwtException(algorithm + " requires an ECPublicKey but got " + material.getClass().getName());
    }

    private static ECPrivateKey ecPrivateKey(XJwtAlgorithm algorithm, Key material) {
        if (material instanceof ECPrivateKey privateKey) {
            return privateKey;
        }
        throw new XJwtException(algorithm + " requires an ECPrivateKey but got " + material.getClass().getName());
    }

    /**
     * {@link XNimbusJwtProcessor} 构造器。
     */
    public static final class Builder {

        private final XJwtKeyResolver keyResolver;
        private XJwtAlgorithm defaultAlgorithm;
        private XJwtVerificationPolicy defaultPolicy;
        private Clock clock = Clock.systemUTC();

        private Builder(XJwtKeyResolver keyResolver) {
            this.keyResolver = Objects.requireNonNull(keyResolver, "keyResolver");
        }

        /**
         * @param algorithm 调用 {@link XJwtProcessor#sign(XJwtClaims)} 时使用的默认算法
         */
        public Builder defaultAlgorithm(XJwtAlgorithm algorithm) {
            this.defaultAlgorithm = algorithm;
            return this;
        }

        /**
         * @param policy 调用 {@link XJwtProcessor#verify(String)} 时使用的默认策略
         */
        public Builder defaultPolicy(XJwtVerificationPolicy policy) {
            this.defaultPolicy = policy;
            return this;
        }

        /**
         * @param clock 校验时间所用时钟，默认系统 UTC 时钟
         */
        public Builder clock(Clock clock) {
            this.clock = Objects.requireNonNull(clock, "clock");
            return this;
        }

        public XNimbusJwtProcessor build() {
            return new XNimbusJwtProcessor(this);
        }
    }
}
