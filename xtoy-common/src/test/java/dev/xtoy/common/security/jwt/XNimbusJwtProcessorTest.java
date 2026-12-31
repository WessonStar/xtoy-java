package dev.xtoy.common.security.jwt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import dev.xtoy.common.security.jwt.XJwtVerificationException.Reason;
import dev.xtoy.common.security.jwt.nimbus.XNimbusJwtProcessor;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.spec.ECGenParameterSpec;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class XNimbusJwtProcessorTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final SecretKey SECRET = new SecretKeySpec(
            "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    private static final SecretKey OTHER_SECRET = new SecretKeySpec(
            "fedcba9876543210fedcba9876543210".getBytes(StandardCharsets.UTF_8), "HmacSHA256");

    private static XJwtClaims claims(Instant expiresAt) {
        return XJwtClaims.builder()
                .issuer("xtoy")
                .subject("user-1")
                .audience(List.of("app", "web"))
                .issuedAt(NOW.minusSeconds(10))
                .expiresAt(expiresAt)
                .notBefore(NOW.minusSeconds(10))
                .jwtId("jti-1")
                .custom(Map.of("tenant", "t1", "level", 3))
                .build();
    }

    private static XJwtVerificationPolicy.XJwtVerificationPolicyBuilder policyBuilder() {
        return XJwtVerificationPolicy.builder()
                .expectedIssuer("xtoy")
                .expectedAudience("app")
                .allowedAlgorithms(Set.of(XJwtAlgorithm.values()))
                .clockSkew(Duration.ofSeconds(30));
    }

    private static XNimbusJwtProcessor hmacProcessor(XJwtKey key) {
        return XNimbusJwtProcessor.builder(XStaticJwtKeyResolver.of(key))
                .defaultAlgorithm(XJwtAlgorithm.HS256)
                .defaultPolicy(policyBuilder().build())
                .clock(CLOCK)
                .build();
    }

    private static KeyPair generate(String algorithm, String curve) throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance(algorithm);
        if (curve != null) {
            generator.initialize(new ECGenParameterSpec(curve));
        } else if ("RSA".equals(algorithm)) {
            generator.initialize(2048);
        }
        return generator.generateKeyPair();
    }

    private static void assertRoundtrip(XJwtAlgorithm algorithm, XJwtKey signingKey, XJwtKey verificationKey) {
        XJwtKey verifyKey = verificationKey == null ? signingKey : verificationKey;
        XNimbusJwtProcessor signer = XNimbusJwtProcessor.builder(XStaticJwtKeyResolver.of(signingKey))
                .defaultAlgorithm(algorithm)
                .clock(CLOCK)
                .build();
        XNimbusJwtProcessor verifier = XNimbusJwtProcessor.builder(XStaticJwtKeyResolver.of(verifyKey))
                .defaultPolicy(policyBuilder().build())
                .clock(CLOCK)
                .build();
        String token = signer.sign(claims(NOW.plusSeconds(600)));
        XJwtClaims decoded = verifier.verify(token);
        assertEquals("xtoy", decoded.issuer());
        assertEquals("user-1", decoded.subject());
        assertEquals(List.of("app", "web"), decoded.audience());
        assertEquals("jti-1", decoded.jwtId());
        assertEquals(NOW.plusSeconds(600), decoded.expiresAt());
        assertEquals(NOW.minusSeconds(10), decoded.issuedAt());
        assertEquals(NOW.minusSeconds(10), decoded.notBefore());
        // 反序列化后整数为 Long，与 JSON 数字的解析结果保持一致
        assertEquals(Map.of("tenant", "t1", "level", 3L), decoded.custom());
        assertEquals("t1", decoded.claim("tenant", String.class).orElseThrow());
        assertEquals(3L, decoded.claim("level", Long.class).orElseThrow());
        assertTrue(decoded.claim("missing").isEmpty());
    }

    @Test
    void hmacRoundtrip() {
        assertRoundtrip(XJwtAlgorithm.HS256, new XJwtKey(null, XJwtAlgorithm.HS256, SECRET), null);
    }

    @Test
    void rsaRoundtrip() throws Exception {
        KeyPair pair = generate("RSA", null);
        assertRoundtrip(XJwtAlgorithm.RS256,
                new XJwtKey(null, XJwtAlgorithm.RS256, pair.getPrivate()),
                new XJwtKey(null, XJwtAlgorithm.RS256, pair.getPublic()));
    }

    @Test
    void pssRoundtrip() throws Exception {
        KeyPair pair = generate("RSA", null);
        assertRoundtrip(XJwtAlgorithm.PS256,
                new XJwtKey(null, XJwtAlgorithm.PS256, pair.getPrivate()),
                new XJwtKey(null, XJwtAlgorithm.PS256, pair.getPublic()));
    }

    @Test
    void ecdsaRoundtrip() throws Exception {
        KeyPair pair = generate("EC", "secp256r1");
        assertRoundtrip(XJwtAlgorithm.ES256,
                new XJwtKey(null, XJwtAlgorithm.ES256, pair.getPrivate()),
                new XJwtKey(null, XJwtAlgorithm.ES256, pair.getPublic()));
    }

    @Test
    void eddsaRoundtrip() throws Exception {
        KeyPair pair = generate("Ed25519", null);
        assertRoundtrip(XJwtAlgorithm.EdDSA,
                new XJwtKey(null, XJwtAlgorithm.EdDSA, pair.getPrivate()),
                new XJwtKey(null, XJwtAlgorithm.EdDSA, pair.getPublic()));
    }

    @Test
    void asymmetricProcessorUsesPublicKeyForVerification() throws Exception {
        KeyPair pair = generate("RSA", null);
        XNimbusJwtProcessor signer = XNimbusJwtProcessor.builder(
                        XStaticJwtKeyResolver.of(new XJwtKey(null, XJwtAlgorithm.RS256, pair.getPrivate())))
                .defaultAlgorithm(XJwtAlgorithm.RS256)
                .build();
        XNimbusJwtProcessor verifier = XNimbusJwtProcessor.builder(
                        XStaticJwtKeyResolver.of(new XJwtKey(null, XJwtAlgorithm.RS256, pair.getPublic())))
                .defaultPolicy(policyBuilder().build())
                .clock(CLOCK)
                .build();
        String token = signer.sign(claims(NOW.plusSeconds(600)));
        assertEquals("user-1", verifier.verify(token).subject());
        assertThrows(XJwtException.class, () -> verifier.sign(claims(NOW.plusSeconds(600))));
    }

    @Test
    void kidRotation() throws Exception {
        KeyPair oldPair = generate("EC", "secp256r1");
        KeyPair newPair = generate("EC", "secp256r1");
        XJwtKey oldKey = new XJwtKey("k1", XJwtAlgorithm.ES256, oldPair.getPrivate());
        XJwtKey newKey = new XJwtKey("k2", XJwtAlgorithm.ES256, newPair.getPrivate());
        XJwtKey oldPublic = new XJwtKey("k1", XJwtAlgorithm.ES256, oldPair.getPublic());
        XJwtKey newPublic = new XJwtKey("k2", XJwtAlgorithm.ES256, newPair.getPublic());

        XStaticJwtKeyResolver signerKeys = XStaticJwtKeyResolver.builder().key(oldKey).key(newKey).build();
        XNimbusJwtProcessor signer = XNimbusJwtProcessor.builder(signerKeys).clock(CLOCK).build();
        String oldToken = signer.sign(new XJwtHeader(XJwtAlgorithm.ES256, "k1"), claims(NOW.plusSeconds(600)));
        String newToken = signer.sign(new XJwtHeader(XJwtAlgorithm.ES256, "k2"), claims(NOW.plusSeconds(600)));

        XNimbusJwtProcessor verifier = XNimbusJwtProcessor.builder(
                        XStaticJwtKeyResolver.builder().key(oldPublic).key(newPublic).build())
                .defaultPolicy(policyBuilder().build())
                .clock(CLOCK)
                .build();
        assertEquals("user-1", verifier.verify(oldToken).subject());
        assertEquals("user-1", verifier.verify(newToken).subject());

        XNimbusJwtProcessor onlyNewKey = XNimbusJwtProcessor.builder(
                        XStaticJwtKeyResolver.builder().key(newPublic).build())
                .defaultPolicy(policyBuilder().build())
                .clock(CLOCK)
                .build();
        XJwtVerificationException error = assertThrows(XJwtVerificationException.class,
                () -> onlyNewKey.verify(oldToken));
        assertEquals(Reason.KEY_NOT_FOUND, error.reason());
    }

    @Test
    void expiredTokenIsRejected() {
        XNimbusJwtProcessor processor = hmacProcessor(new XJwtKey(null, XJwtAlgorithm.HS256, SECRET));
        String token = processor.sign(claims(NOW.minusSeconds(60)));
        XJwtVerificationException error = assertThrows(XJwtVerificationException.class,
                () -> processor.verify(token));
        assertEquals(Reason.EXPIRED, error.reason());
    }

    @Test
    void clockSkewToleratesSmallDrift() {
        XNimbusJwtProcessor processor = hmacProcessor(new XJwtKey(null, XJwtAlgorithm.HS256, SECRET));
        String token = processor.sign(claims(NOW.minusSeconds(10)));
        assertEquals("user-1", processor.verify(token).subject());
    }

    @Test
    void tokenNotYetValidIsRejected() {
        XNimbusJwtProcessor processor = hmacProcessor(new XJwtKey(null, XJwtAlgorithm.HS256, SECRET));
        XJwtClaims claims = XJwtClaims.builder()
                .subject("user-1")
                .expiresAt(NOW.plusSeconds(600))
                .notBefore(NOW.plusSeconds(300))
                .build();
        String token = processor.sign(claims);
        XJwtVerificationException error = assertThrows(XJwtVerificationException.class,
                () -> processor.verify(token));
        assertEquals(Reason.NOT_YET_VALID, error.reason());
    }

    @Test
    void wrongSecretIsRejected() {
        XNimbusJwtProcessor signer = hmacProcessor(new XJwtKey(null, XJwtAlgorithm.HS256, SECRET));
        XNimbusJwtProcessor verifier = hmacProcessor(new XJwtKey(null, XJwtAlgorithm.HS256, OTHER_SECRET));
        String token = signer.sign(claims(NOW.plusSeconds(600)));
        XJwtVerificationException error = assertThrows(XJwtVerificationException.class,
                () -> verifier.verify(token));
        assertEquals(Reason.INVALID_SIGNATURE, error.reason());
    }

    @Test
    void tamperedPayloadIsRejected() {
        XNimbusJwtProcessor processor = hmacProcessor(new XJwtKey(null, XJwtAlgorithm.HS256, SECRET));
        String token = processor.sign(claims(NOW.plusSeconds(600)));
        String[] parts = token.split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8)
                .replace("user-1", "user-2");
        String tampered = parts[0] + "." + Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8)) + "." + parts[2];
        XJwtVerificationException error = assertThrows(XJwtVerificationException.class,
                () -> processor.verify(tampered));
        assertEquals(Reason.INVALID_SIGNATURE, error.reason());
    }

    @Test
    void algorithmNotInWhitelistIsRejected() {
        XNimbusJwtProcessor processor = hmacProcessor(new XJwtKey(null, XJwtAlgorithm.HS256, SECRET));
        String token = processor.sign(claims(NOW.plusSeconds(600)));
        XJwtVerificationPolicy hs512Only = XJwtVerificationPolicy.builder()
                .allowedAlgorithms(Set.of(XJwtAlgorithm.HS512))
                .build();
        XJwtVerificationException error = assertThrows(XJwtVerificationException.class,
                () -> processor.verify(token, hs512Only));
        assertEquals(Reason.UNSUPPORTED_ALGORITHM, error.reason());
    }

    @Test
    void unsignedTokenIsRejected() {
        XNimbusJwtProcessor processor = hmacProcessor(new XJwtKey(null, XJwtAlgorithm.HS256, SECRET));
        String header = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"alg\":\"none\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        String payload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"attacker\",\"exp\":9999999999}".getBytes(StandardCharsets.UTF_8));
        String token = header + "." + payload + ".";
        XJwtVerificationException error = assertThrows(XJwtVerificationException.class,
                () -> processor.verify(token));
        // 空签名的 alg=none 令牌在解析阶段即被拒绝
        assertEquals(Reason.MALFORMED, error.reason());
    }

    @Test
    void issuerAndAudienceMismatchAreRejected() {
        XNimbusJwtProcessor processor = hmacProcessor(new XJwtKey(null, XJwtAlgorithm.HS256, SECRET));
        String token = processor.sign(claims(NOW.plusSeconds(600)));
        XJwtVerificationPolicy wrongIssuer = XJwtVerificationPolicy.builder()
                .expectedIssuer("other")
                .allowedAlgorithms(Set.of(XJwtAlgorithm.HS256))
                .build();
        assertEquals(Reason.ISSUER_MISMATCH, assertThrows(XJwtVerificationException.class,
                () -> processor.verify(token, wrongIssuer)).reason());
        XJwtVerificationPolicy wrongAudience = XJwtVerificationPolicy.builder()
                .expectedAudience("other")
                .allowedAlgorithms(Set.of(XJwtAlgorithm.HS256))
                .build();
        assertEquals(Reason.AUDIENCE_MISMATCH, assertThrows(XJwtVerificationException.class,
                () -> processor.verify(token, wrongAudience)).reason());
    }

    @Test
    void tokenWithoutExpIsRejected() throws Exception {
        SignedJWT jwt = new SignedJWT(new JWSHeader(com.nimbusds.jose.JWSAlgorithm.HS256),
                new JWTClaimsSet.Builder().subject("user-1").build());
        jwt.sign(new MACSigner(SECRET));
        XNimbusJwtProcessor processor = hmacProcessor(new XJwtKey(null, XJwtAlgorithm.HS256, SECRET));
        XJwtVerificationException error = assertThrows(XJwtVerificationException.class,
                () -> processor.verify(jwt.serialize()));
        assertEquals(Reason.MISSING_CLAIM, error.reason());
    }

    @Test
    void malformedTokenIsRejected() {
        XNimbusJwtProcessor processor = hmacProcessor(new XJwtKey(null, XJwtAlgorithm.HS256, SECRET));
        assertEquals(Reason.MALFORMED, assertThrows(XJwtVerificationException.class,
                () -> processor.verify("not-a-jwt")).reason());
        assertEquals(Reason.MALFORMED, assertThrows(XJwtVerificationException.class,
                () -> processor.verify("")).reason());
    }

    @Test
    void peekHeaderReadsKidAndTypeWithoutVerifying() throws Exception {
        KeyPair pair = generate("EC", "secp256r1");
        XNimbusJwtProcessor signer = XNimbusJwtProcessor.builder(XStaticJwtKeyResolver.builder()
                        .key(new XJwtKey("k1", XJwtAlgorithm.ES256, pair.getPrivate())).build())
                .clock(CLOCK)
                .build();
        String token = signer.sign(new XJwtHeader(XJwtAlgorithm.ES256, "k1", "at+jwt"),
                claims(NOW.plusSeconds(600)));
        XJwtHeader header = signer.peekHeader(token);
        assertEquals(XJwtAlgorithm.ES256, header.algorithm());
        assertEquals("k1", header.keyId());
        assertEquals("at+jwt", header.type());

        XJwtHeader tampered = signer.peekHeader(token.substring(0, token.length() - 2) + "xx");
        assertNotNull(tampered.algorithm());
        assertFalse(tampered.keyId().isEmpty());
    }

    @Test
    void signWithoutDefaultAlgorithmFails() {
        XNimbusJwtProcessor processor = XNimbusJwtProcessor.builder(
                XStaticJwtKeyResolver.of(new XJwtKey(null, XJwtAlgorithm.HS256, SECRET))).build();
        assertThrows(XJwtException.class, () -> processor.sign(claims(NOW.plusSeconds(600))));
    }

    @Test
    void verifyWithoutDefaultPolicyFails() {
        XNimbusJwtProcessor processor = XNimbusJwtProcessor.builder(
                        XStaticJwtKeyResolver.of(new XJwtKey(null, XJwtAlgorithm.HS256, SECRET)))
                .defaultAlgorithm(XJwtAlgorithm.HS256)
                .build();
        String token = processor.sign(claims(NOW.plusSeconds(600)));
        assertThrows(XJwtException.class, () -> processor.verify(token));
    }

    @Test
    void policyRequiresAlgorithmWhitelist() {
        assertThrows(IllegalArgumentException.class, () -> XJwtVerificationPolicy.builder().build());
    }

    @Test
    void claimsRejectRegisteredNameShadowingAndMissingFields() {
        assertThrows(IllegalArgumentException.class, () -> XJwtClaims.builder()
                .subject("user-1")
                .expiresAt(NOW.plusSeconds(60))
                .custom(Map.of("exp", 1))
                .build());
        assertThrows(NullPointerException.class, () -> XJwtClaims.builder().subject("user-1").build());
        assertThrows(NullPointerException.class,
                () -> XJwtClaims.builder().expiresAt(NOW.plusSeconds(60)).build());
    }

    static Stream<Arguments> allAlgorithms() throws Exception {
        List<Arguments> cases = new ArrayList<>();
        SecretKey hmacKey = new SecretKeySpec(new byte[64], "HmacSHA512");
        for (XJwtAlgorithm algorithm : List.of(XJwtAlgorithm.HS256, XJwtAlgorithm.HS384, XJwtAlgorithm.HS512)) {
            cases.add(Arguments.of(algorithm, new XJwtKey(null, algorithm, hmacKey), null));
        }
        KeyPair rsa = generate("RSA", null);
        for (XJwtAlgorithm algorithm : List.of(XJwtAlgorithm.RS256, XJwtAlgorithm.RS384, XJwtAlgorithm.RS512,
                XJwtAlgorithm.PS256, XJwtAlgorithm.PS384, XJwtAlgorithm.PS512)) {
            cases.add(Arguments.of(algorithm,
                    new XJwtKey(null, algorithm, rsa.getPrivate()),
                    new XJwtKey(null, algorithm, rsa.getPublic())));
        }
        Map<XJwtAlgorithm, String> curves = Map.of(
                XJwtAlgorithm.ES256, "secp256r1",
                XJwtAlgorithm.ES384, "secp384r1",
                XJwtAlgorithm.ES512, "secp521r1");
        for (Map.Entry<XJwtAlgorithm, String> entry : curves.entrySet()) {
            KeyPair ec = generate("EC", entry.getValue());
            XJwtAlgorithm algorithm = entry.getKey();
            cases.add(Arguments.of(algorithm,
                    new XJwtKey(null, algorithm, ec.getPrivate()),
                    new XJwtKey(null, algorithm, ec.getPublic())));
        }
        KeyPair ed = generate("Ed25519", null);
        cases.add(Arguments.of(XJwtAlgorithm.EdDSA,
                new XJwtKey(null, XJwtAlgorithm.EdDSA, ed.getPrivate()),
                new XJwtKey(null, XJwtAlgorithm.EdDSA, ed.getPublic())));
        return cases.stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("allAlgorithms")
    void everySupportedAlgorithmRoundtrips(XJwtAlgorithm algorithm, XJwtKey signingKey, XJwtKey verificationKey) {
        assertRoundtrip(algorithm, signingKey, verificationKey);
    }

    @Test
    void clockSkewBoundaryIsInclusive() {
        XNimbusJwtProcessor processor = hmacProcessor(new XJwtKey(null, XJwtAlgorithm.HS256, SECRET));
        // clockSkew = 30s：恰好落在边界上仍有效，超出 1 秒即拒绝
        assertEquals("user-1", processor.verify(processor.sign(claims(NOW.minusSeconds(30)))).subject());
        assertEquals(Reason.EXPIRED, assertThrows(XJwtVerificationException.class,
                () -> processor.verify(processor.sign(claims(NOW.minusSeconds(31))))).reason());

        XJwtClaims notBeforeEdge = XJwtClaims.builder()
                .issuer("xtoy")
                .subject("user-1")
                .audience(List.of("app"))
                .expiresAt(NOW.plusSeconds(600))
                .notBefore(NOW.plusSeconds(30))
                .build();
        assertEquals("user-1", processor.verify(processor.sign(notBeforeEdge)).subject());

        XJwtClaims notBeforeTooEarly = XJwtClaims.builder()
                .issuer("xtoy")
                .subject("user-1")
                .audience(List.of("app"))
                .expiresAt(NOW.plusSeconds(600))
                .notBefore(NOW.plusSeconds(31))
                .build();
        assertEquals(Reason.NOT_YET_VALID, assertThrows(XJwtVerificationException.class,
                () -> processor.verify(processor.sign(notBeforeTooEarly))).reason());
    }

    @Test
    void verificationTriesAllCandidateKeysAndSkipsMismatchedAlgorithm() {
        XJwtKey wrongSecret = new XJwtKey(null, XJwtAlgorithm.HS256, OTHER_SECRET);
        XJwtKey wrongAlgorithm = new XJwtKey(null, XJwtAlgorithm.HS512, OTHER_SECRET);
        XJwtKey rightKey = new XJwtKey(null, XJwtAlgorithm.HS256, SECRET);
        XJwtKeyResolver resolver = new XJwtKeyResolver() {
            @Override
            public XJwtKey signingKey(XJwtAlgorithm algorithm, String keyId) {
                return null;
            }

            @Override
            public List<XJwtKey> verificationKeys(XJwtAlgorithm algorithm, String keyId) {
                return List.of(wrongSecret, wrongAlgorithm, rightKey);
            }
        };
        XNimbusJwtProcessor verifier = XNimbusJwtProcessor.builder(resolver)
                .defaultPolicy(policyBuilder().build())
                .clock(CLOCK)
                .build();
        String token = hmacProcessor(new XJwtKey(null, XJwtAlgorithm.HS256, SECRET))
                .sign(claims(NOW.plusSeconds(600)));
        assertEquals("user-1", verifier.verify(token).subject());
    }

    @Test
    void unknownAlgorithmInHeaderIsRejected() {
        XNimbusJwtProcessor processor = hmacProcessor(new XJwtKey(null, XJwtAlgorithm.HS256, SECRET));
        String token = rawToken("HS1");
        assertEquals(Reason.UNSUPPORTED_ALGORITHM, assertThrows(XJwtVerificationException.class,
                () -> processor.verify(token)).reason());
        assertEquals(Reason.UNSUPPORTED_ALGORITHM, assertThrows(XJwtVerificationException.class,
                () -> processor.peekHeader(token)).reason());
    }

    @Test
    void peekHeaderOnMalformedTokenIsRejected() {
        XNimbusJwtProcessor processor = hmacProcessor(new XJwtKey(null, XJwtAlgorithm.HS256, SECRET));
        assertEquals(Reason.MALFORMED, assertThrows(XJwtVerificationException.class,
                () -> processor.peekHeader("a.b")).reason());
    }

    @Test
    void tokenWithoutSubjectIsRejected() throws Exception {
        SignedJWT jwt = new SignedJWT(new JWSHeader(com.nimbusds.jose.JWSAlgorithm.HS256),
                new JWTClaimsSet.Builder()
                        .issuer("xtoy")
                        .subject("user-1")
                        .audience("app")
                        .expirationTime(Date.from(NOW.plusSeconds(600)))
                        .build());
        jwt.sign(new MACSigner(SECRET));
        XNimbusJwtProcessor processor = hmacProcessor(new XJwtKey(null, XJwtAlgorithm.HS256, SECRET));
        assertEquals("user-1", processor.verify(jwt.serialize()).subject());

        SignedJWT withoutSubject = new SignedJWT(new JWSHeader(com.nimbusds.jose.JWSAlgorithm.HS256),
                new JWTClaimsSet.Builder()
                        .issuer("xtoy")
                        .audience("app")
                        .expirationTime(Date.from(NOW.plusSeconds(600)))
                        .build());
        withoutSubject.sign(new MACSigner(SECRET));
        assertEquals(Reason.MISSING_CLAIM, assertThrows(XJwtVerificationException.class,
                () -> processor.verify(withoutSubject.serialize())).reason());
    }

    @Test
    void nestedCustomClaimsRoundtripAsJsonTypes() {
        XNimbusJwtProcessor processor = hmacProcessor(new XJwtKey(null, XJwtAlgorithm.HS256, SECRET));
        XJwtClaims claims = XJwtClaims.builder()
                .issuer("xtoy")
                .subject("user-1")
                .audience(List.of("app"))
                .expiresAt(NOW.plusSeconds(600))
                .custom(Map.of(
                        "roles", List.of("admin", "ops"),
                        "meta", Map.of("region", "cn", "quota", 10)))
                .build();
        XJwtClaims decoded = processor.verify(processor.sign(claims));
        assertEquals(List.of("admin", "ops"), decoded.claim("roles", List.class).orElseThrow());
        assertEquals(Map.of("region", "cn", "quota", 10L), decoded.claim("meta", Map.class).orElseThrow());
    }

    @Test
    void policyWithoutIssuerAndAudienceSkipsThoseChecks() {
        XNimbusJwtProcessor processor = hmacProcessor(new XJwtKey(null, XJwtAlgorithm.HS256, SECRET));
        XJwtClaims other = XJwtClaims.builder()
                .issuer("someone-else")
                .subject("user-1")
                .audience(List.of("other-app"))
                .expiresAt(NOW.plusSeconds(600))
                .build();
        String token = processor.sign(other);
        XJwtVerificationPolicy permissive = XJwtVerificationPolicy.builder()
                .allowedAlgorithms(Set.of(XJwtAlgorithm.HS256))
                .build();
        XJwtClaims decoded = processor.verify(token, permissive);
        assertEquals("someone-else", decoded.issuer());
        assertEquals(List.of("other-app"), decoded.audience());
    }

    @Test
    void signingWithUnknownKidFails() {
        XNimbusJwtProcessor processor = XNimbusJwtProcessor.builder(
                        XStaticJwtKeyResolver.of(new XJwtKey(null, XJwtAlgorithm.HS256, SECRET)))
                .defaultAlgorithm(XJwtAlgorithm.HS256)
                .clock(CLOCK)
                .build();
        assertThrows(XJwtException.class, () -> processor.sign(
                new XJwtHeader(XJwtAlgorithm.HS256, "missing"), claims(NOW.plusSeconds(600))));
    }

    @Test
    void wrongKeyMaterialTypeIsReportedAsJwtException() throws Exception {
        KeyPair rsa = generate("RSA", null);
        XNimbusJwtProcessor signer = hmacProcessor(new XJwtKey(null, XJwtAlgorithm.HS256, SECRET));
        String token = signer.sign(claims(NOW.plusSeconds(600)));

        XNimbusJwtProcessor misconfiguredSigner = XNimbusJwtProcessor.builder(
                        XStaticJwtKeyResolver.of(new XJwtKey(null, XJwtAlgorithm.HS256, rsa.getPublic())))
                .defaultAlgorithm(XJwtAlgorithm.HS256)
                .clock(CLOCK)
                .build();
        assertThrows(XJwtException.class, () -> misconfiguredSigner.sign(claims(NOW.plusSeconds(600))));

        XNimbusJwtProcessor misconfiguredVerifier = XNimbusJwtProcessor.builder(
                        XStaticJwtKeyResolver.of(new XJwtKey(null, XJwtAlgorithm.HS256, rsa.getPublic())))
                .defaultPolicy(policyBuilder().build())
                .clock(CLOCK)
                .build();
        assertThrows(XJwtException.class, () -> misconfiguredVerifier.verify(token));
    }

    @Test
    void builderRejectsNullArguments() {
        assertThrows(NullPointerException.class, () -> XNimbusJwtProcessor.builder(null));
        XNimbusJwtProcessor.Builder builder = XNimbusJwtProcessor.builder(
                XStaticJwtKeyResolver.of(new XJwtKey(null, XJwtAlgorithm.HS256, SECRET)));
        assertThrows(NullPointerException.class, () -> builder.clock(null));
    }

    private static String rawToken(String algorithm) {
        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        String header = encoder.encodeToString(
                ("{\"alg\":\"" + algorithm + "\",\"typ\":\"JWT\"}").getBytes(StandardCharsets.UTF_8));
        String payload = encoder.encodeToString(
                "{\"sub\":\"user-1\",\"exp\":4102444800}".getBytes(StandardCharsets.UTF_8));
        return header + "." + payload + ".c2ln";
    }
}
