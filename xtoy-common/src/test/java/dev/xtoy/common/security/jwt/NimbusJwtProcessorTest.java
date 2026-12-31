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
import dev.xtoy.common.security.jwt.JwtVerificationException.Reason;
import dev.xtoy.common.security.jwt.nimbus.NimbusJwtProcessor;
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

class NimbusJwtProcessorTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final SecretKey SECRET = new SecretKeySpec(
            "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    private static final SecretKey OTHER_SECRET = new SecretKeySpec(
            "fedcba9876543210fedcba9876543210".getBytes(StandardCharsets.UTF_8), "HmacSHA256");

    private static JwtClaims claims(Instant expiresAt) {
        return JwtClaims.builder()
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

    private static JwtVerificationPolicy.JwtVerificationPolicyBuilder policyBuilder() {
        return JwtVerificationPolicy.builder()
                .expectedIssuer("xtoy")
                .expectedAudience("app")
                .allowedAlgorithms(Set.of(JwtAlgorithm.values()))
                .clockSkew(Duration.ofSeconds(30));
    }

    private static NimbusJwtProcessor hmacProcessor(JwtKey key) {
        return NimbusJwtProcessor.builder(StaticJwtKeyResolver.of(key))
                .defaultAlgorithm(JwtAlgorithm.HS256)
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

    private static void assertRoundtrip(JwtAlgorithm algorithm, JwtKey signingKey, JwtKey verificationKey) {
        JwtKey verifyKey = verificationKey == null ? signingKey : verificationKey;
        NimbusJwtProcessor signer = NimbusJwtProcessor.builder(StaticJwtKeyResolver.of(signingKey))
                .defaultAlgorithm(algorithm)
                .clock(CLOCK)
                .build();
        NimbusJwtProcessor verifier = NimbusJwtProcessor.builder(StaticJwtKeyResolver.of(verifyKey))
                .defaultPolicy(policyBuilder().build())
                .clock(CLOCK)
                .build();
        String token = signer.sign(claims(NOW.plusSeconds(600)));
        JwtClaims decoded = verifier.verify(token);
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
        assertRoundtrip(JwtAlgorithm.HS256, new JwtKey(null, JwtAlgorithm.HS256, SECRET), null);
    }

    @Test
    void rsaRoundtrip() throws Exception {
        KeyPair pair = generate("RSA", null);
        assertRoundtrip(JwtAlgorithm.RS256,
                new JwtKey(null, JwtAlgorithm.RS256, pair.getPrivate()),
                new JwtKey(null, JwtAlgorithm.RS256, pair.getPublic()));
    }

    @Test
    void pssRoundtrip() throws Exception {
        KeyPair pair = generate("RSA", null);
        assertRoundtrip(JwtAlgorithm.PS256,
                new JwtKey(null, JwtAlgorithm.PS256, pair.getPrivate()),
                new JwtKey(null, JwtAlgorithm.PS256, pair.getPublic()));
    }

    @Test
    void ecdsaRoundtrip() throws Exception {
        KeyPair pair = generate("EC", "secp256r1");
        assertRoundtrip(JwtAlgorithm.ES256,
                new JwtKey(null, JwtAlgorithm.ES256, pair.getPrivate()),
                new JwtKey(null, JwtAlgorithm.ES256, pair.getPublic()));
    }

    @Test
    void eddsaRoundtrip() throws Exception {
        KeyPair pair = generate("Ed25519", null);
        assertRoundtrip(JwtAlgorithm.EdDSA,
                new JwtKey(null, JwtAlgorithm.EdDSA, pair.getPrivate()),
                new JwtKey(null, JwtAlgorithm.EdDSA, pair.getPublic()));
    }

    @Test
    void asymmetricProcessorUsesPublicKeyForVerification() throws Exception {
        KeyPair pair = generate("RSA", null);
        NimbusJwtProcessor signer = NimbusJwtProcessor.builder(
                        StaticJwtKeyResolver.of(new JwtKey(null, JwtAlgorithm.RS256, pair.getPrivate())))
                .defaultAlgorithm(JwtAlgorithm.RS256)
                .build();
        NimbusJwtProcessor verifier = NimbusJwtProcessor.builder(
                        StaticJwtKeyResolver.of(new JwtKey(null, JwtAlgorithm.RS256, pair.getPublic())))
                .defaultPolicy(policyBuilder().build())
                .clock(CLOCK)
                .build();
        String token = signer.sign(claims(NOW.plusSeconds(600)));
        assertEquals("user-1", verifier.verify(token).subject());
        assertThrows(JwtException.class, () -> verifier.sign(claims(NOW.plusSeconds(600))));
    }

    @Test
    void kidRotation() throws Exception {
        KeyPair oldPair = generate("EC", "secp256r1");
        KeyPair newPair = generate("EC", "secp256r1");
        JwtKey oldKey = new JwtKey("k1", JwtAlgorithm.ES256, oldPair.getPrivate());
        JwtKey newKey = new JwtKey("k2", JwtAlgorithm.ES256, newPair.getPrivate());
        JwtKey oldPublic = new JwtKey("k1", JwtAlgorithm.ES256, oldPair.getPublic());
        JwtKey newPublic = new JwtKey("k2", JwtAlgorithm.ES256, newPair.getPublic());

        StaticJwtKeyResolver signerKeys = StaticJwtKeyResolver.builder().key(oldKey).key(newKey).build();
        NimbusJwtProcessor signer = NimbusJwtProcessor.builder(signerKeys).clock(CLOCK).build();
        String oldToken = signer.sign(new JwtHeader(JwtAlgorithm.ES256, "k1"), claims(NOW.plusSeconds(600)));
        String newToken = signer.sign(new JwtHeader(JwtAlgorithm.ES256, "k2"), claims(NOW.plusSeconds(600)));

        NimbusJwtProcessor verifier = NimbusJwtProcessor.builder(
                        StaticJwtKeyResolver.builder().key(oldPublic).key(newPublic).build())
                .defaultPolicy(policyBuilder().build())
                .clock(CLOCK)
                .build();
        assertEquals("user-1", verifier.verify(oldToken).subject());
        assertEquals("user-1", verifier.verify(newToken).subject());

        NimbusJwtProcessor onlyNewKey = NimbusJwtProcessor.builder(
                        StaticJwtKeyResolver.builder().key(newPublic).build())
                .defaultPolicy(policyBuilder().build())
                .clock(CLOCK)
                .build();
        JwtVerificationException error = assertThrows(JwtVerificationException.class,
                () -> onlyNewKey.verify(oldToken));
        assertEquals(Reason.KEY_NOT_FOUND, error.reason());
    }

    @Test
    void expiredTokenIsRejected() {
        NimbusJwtProcessor processor = hmacProcessor(new JwtKey(null, JwtAlgorithm.HS256, SECRET));
        String token = processor.sign(claims(NOW.minusSeconds(60)));
        JwtVerificationException error = assertThrows(JwtVerificationException.class,
                () -> processor.verify(token));
        assertEquals(Reason.EXPIRED, error.reason());
    }

    @Test
    void clockSkewToleratesSmallDrift() {
        NimbusJwtProcessor processor = hmacProcessor(new JwtKey(null, JwtAlgorithm.HS256, SECRET));
        String token = processor.sign(claims(NOW.minusSeconds(10)));
        assertEquals("user-1", processor.verify(token).subject());
    }

    @Test
    void tokenNotYetValidIsRejected() {
        NimbusJwtProcessor processor = hmacProcessor(new JwtKey(null, JwtAlgorithm.HS256, SECRET));
        JwtClaims claims = JwtClaims.builder()
                .subject("user-1")
                .expiresAt(NOW.plusSeconds(600))
                .notBefore(NOW.plusSeconds(300))
                .build();
        String token = processor.sign(claims);
        JwtVerificationException error = assertThrows(JwtVerificationException.class,
                () -> processor.verify(token));
        assertEquals(Reason.NOT_YET_VALID, error.reason());
    }

    @Test
    void wrongSecretIsRejected() {
        NimbusJwtProcessor signer = hmacProcessor(new JwtKey(null, JwtAlgorithm.HS256, SECRET));
        NimbusJwtProcessor verifier = hmacProcessor(new JwtKey(null, JwtAlgorithm.HS256, OTHER_SECRET));
        String token = signer.sign(claims(NOW.plusSeconds(600)));
        JwtVerificationException error = assertThrows(JwtVerificationException.class,
                () -> verifier.verify(token));
        assertEquals(Reason.INVALID_SIGNATURE, error.reason());
    }

    @Test
    void tamperedPayloadIsRejected() {
        NimbusJwtProcessor processor = hmacProcessor(new JwtKey(null, JwtAlgorithm.HS256, SECRET));
        String token = processor.sign(claims(NOW.plusSeconds(600)));
        String[] parts = token.split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8)
                .replace("user-1", "user-2");
        String tampered = parts[0] + "." + Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8)) + "." + parts[2];
        JwtVerificationException error = assertThrows(JwtVerificationException.class,
                () -> processor.verify(tampered));
        assertEquals(Reason.INVALID_SIGNATURE, error.reason());
    }

    @Test
    void algorithmNotInWhitelistIsRejected() {
        NimbusJwtProcessor processor = hmacProcessor(new JwtKey(null, JwtAlgorithm.HS256, SECRET));
        String token = processor.sign(claims(NOW.plusSeconds(600)));
        JwtVerificationPolicy hs512Only = JwtVerificationPolicy.builder()
                .allowedAlgorithms(Set.of(JwtAlgorithm.HS512))
                .build();
        JwtVerificationException error = assertThrows(JwtVerificationException.class,
                () -> processor.verify(token, hs512Only));
        assertEquals(Reason.UNSUPPORTED_ALGORITHM, error.reason());
    }

    @Test
    void unsignedTokenIsRejected() {
        NimbusJwtProcessor processor = hmacProcessor(new JwtKey(null, JwtAlgorithm.HS256, SECRET));
        String header = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"alg\":\"none\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        String payload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"attacker\",\"exp\":9999999999}".getBytes(StandardCharsets.UTF_8));
        String token = header + "." + payload + ".";
        JwtVerificationException error = assertThrows(JwtVerificationException.class,
                () -> processor.verify(token));
        // 空签名的 alg=none 令牌在解析阶段即被拒绝
        assertEquals(Reason.MALFORMED, error.reason());
    }

    @Test
    void issuerAndAudienceMismatchAreRejected() {
        NimbusJwtProcessor processor = hmacProcessor(new JwtKey(null, JwtAlgorithm.HS256, SECRET));
        String token = processor.sign(claims(NOW.plusSeconds(600)));
        JwtVerificationPolicy wrongIssuer = JwtVerificationPolicy.builder()
                .expectedIssuer("other")
                .allowedAlgorithms(Set.of(JwtAlgorithm.HS256))
                .build();
        assertEquals(Reason.ISSUER_MISMATCH, assertThrows(JwtVerificationException.class,
                () -> processor.verify(token, wrongIssuer)).reason());
        JwtVerificationPolicy wrongAudience = JwtVerificationPolicy.builder()
                .expectedAudience("other")
                .allowedAlgorithms(Set.of(JwtAlgorithm.HS256))
                .build();
        assertEquals(Reason.AUDIENCE_MISMATCH, assertThrows(JwtVerificationException.class,
                () -> processor.verify(token, wrongAudience)).reason());
    }

    @Test
    void tokenWithoutExpIsRejected() throws Exception {
        SignedJWT jwt = new SignedJWT(new JWSHeader(com.nimbusds.jose.JWSAlgorithm.HS256),
                new JWTClaimsSet.Builder().subject("user-1").build());
        jwt.sign(new MACSigner(SECRET));
        NimbusJwtProcessor processor = hmacProcessor(new JwtKey(null, JwtAlgorithm.HS256, SECRET));
        JwtVerificationException error = assertThrows(JwtVerificationException.class,
                () -> processor.verify(jwt.serialize()));
        assertEquals(Reason.MISSING_CLAIM, error.reason());
    }

    @Test
    void malformedTokenIsRejected() {
        NimbusJwtProcessor processor = hmacProcessor(new JwtKey(null, JwtAlgorithm.HS256, SECRET));
        assertEquals(Reason.MALFORMED, assertThrows(JwtVerificationException.class,
                () -> processor.verify("not-a-jwt")).reason());
        assertEquals(Reason.MALFORMED, assertThrows(JwtVerificationException.class,
                () -> processor.verify("")).reason());
    }

    @Test
    void peekHeaderReadsKidAndTypeWithoutVerifying() throws Exception {
        KeyPair pair = generate("EC", "secp256r1");
        NimbusJwtProcessor signer = NimbusJwtProcessor.builder(StaticJwtKeyResolver.builder()
                        .key(new JwtKey("k1", JwtAlgorithm.ES256, pair.getPrivate())).build())
                .clock(CLOCK)
                .build();
        String token = signer.sign(new JwtHeader(JwtAlgorithm.ES256, "k1", "at+jwt"),
                claims(NOW.plusSeconds(600)));
        JwtHeader header = signer.peekHeader(token);
        assertEquals(JwtAlgorithm.ES256, header.algorithm());
        assertEquals("k1", header.keyId());
        assertEquals("at+jwt", header.type());

        JwtHeader tampered = signer.peekHeader(token.substring(0, token.length() - 2) + "xx");
        assertNotNull(tampered.algorithm());
        assertFalse(tampered.keyId().isEmpty());
    }

    @Test
    void signWithoutDefaultAlgorithmFails() {
        NimbusJwtProcessor processor = NimbusJwtProcessor.builder(
                StaticJwtKeyResolver.of(new JwtKey(null, JwtAlgorithm.HS256, SECRET))).build();
        assertThrows(JwtException.class, () -> processor.sign(claims(NOW.plusSeconds(600))));
    }

    @Test
    void verifyWithoutDefaultPolicyFails() {
        NimbusJwtProcessor processor = NimbusJwtProcessor.builder(
                        StaticJwtKeyResolver.of(new JwtKey(null, JwtAlgorithm.HS256, SECRET)))
                .defaultAlgorithm(JwtAlgorithm.HS256)
                .build();
        String token = processor.sign(claims(NOW.plusSeconds(600)));
        assertThrows(JwtException.class, () -> processor.verify(token));
    }

    @Test
    void policyRequiresAlgorithmWhitelist() {
        assertThrows(IllegalArgumentException.class, () -> JwtVerificationPolicy.builder().build());
    }

    @Test
    void claimsRejectRegisteredNameShadowingAndMissingFields() {
        assertThrows(IllegalArgumentException.class, () -> JwtClaims.builder()
                .subject("user-1")
                .expiresAt(NOW.plusSeconds(60))
                .custom(Map.of("exp", 1))
                .build());
        assertThrows(NullPointerException.class, () -> JwtClaims.builder().subject("user-1").build());
        assertThrows(NullPointerException.class,
                () -> JwtClaims.builder().expiresAt(NOW.plusSeconds(60)).build());
    }

    static Stream<Arguments> allAlgorithms() throws Exception {
        List<Arguments> cases = new ArrayList<>();
        SecretKey hmacKey = new SecretKeySpec(new byte[64], "HmacSHA512");
        for (JwtAlgorithm algorithm : List.of(JwtAlgorithm.HS256, JwtAlgorithm.HS384, JwtAlgorithm.HS512)) {
            cases.add(Arguments.of(algorithm, new JwtKey(null, algorithm, hmacKey), null));
        }
        KeyPair rsa = generate("RSA", null);
        for (JwtAlgorithm algorithm : List.of(JwtAlgorithm.RS256, JwtAlgorithm.RS384, JwtAlgorithm.RS512,
                JwtAlgorithm.PS256, JwtAlgorithm.PS384, JwtAlgorithm.PS512)) {
            cases.add(Arguments.of(algorithm,
                    new JwtKey(null, algorithm, rsa.getPrivate()),
                    new JwtKey(null, algorithm, rsa.getPublic())));
        }
        Map<JwtAlgorithm, String> curves = Map.of(
                JwtAlgorithm.ES256, "secp256r1",
                JwtAlgorithm.ES384, "secp384r1",
                JwtAlgorithm.ES512, "secp521r1");
        for (Map.Entry<JwtAlgorithm, String> entry : curves.entrySet()) {
            KeyPair ec = generate("EC", entry.getValue());
            JwtAlgorithm algorithm = entry.getKey();
            cases.add(Arguments.of(algorithm,
                    new JwtKey(null, algorithm, ec.getPrivate()),
                    new JwtKey(null, algorithm, ec.getPublic())));
        }
        KeyPair ed = generate("Ed25519", null);
        cases.add(Arguments.of(JwtAlgorithm.EdDSA,
                new JwtKey(null, JwtAlgorithm.EdDSA, ed.getPrivate()),
                new JwtKey(null, JwtAlgorithm.EdDSA, ed.getPublic())));
        return cases.stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("allAlgorithms")
    void everySupportedAlgorithmRoundtrips(JwtAlgorithm algorithm, JwtKey signingKey, JwtKey verificationKey) {
        assertRoundtrip(algorithm, signingKey, verificationKey);
    }

    @Test
    void clockSkewBoundaryIsInclusive() {
        NimbusJwtProcessor processor = hmacProcessor(new JwtKey(null, JwtAlgorithm.HS256, SECRET));
        // clockSkew = 30s：恰好落在边界上仍有效，超出 1 秒即拒绝
        assertEquals("user-1", processor.verify(processor.sign(claims(NOW.minusSeconds(30)))).subject());
        assertEquals(Reason.EXPIRED, assertThrows(JwtVerificationException.class,
                () -> processor.verify(processor.sign(claims(NOW.minusSeconds(31))))).reason());

        JwtClaims notBeforeEdge = JwtClaims.builder()
                .issuer("xtoy")
                .subject("user-1")
                .audience(List.of("app"))
                .expiresAt(NOW.plusSeconds(600))
                .notBefore(NOW.plusSeconds(30))
                .build();
        assertEquals("user-1", processor.verify(processor.sign(notBeforeEdge)).subject());

        JwtClaims notBeforeTooEarly = JwtClaims.builder()
                .issuer("xtoy")
                .subject("user-1")
                .audience(List.of("app"))
                .expiresAt(NOW.plusSeconds(600))
                .notBefore(NOW.plusSeconds(31))
                .build();
        assertEquals(Reason.NOT_YET_VALID, assertThrows(JwtVerificationException.class,
                () -> processor.verify(processor.sign(notBeforeTooEarly))).reason());
    }

    @Test
    void verificationTriesAllCandidateKeysAndSkipsMismatchedAlgorithm() {
        JwtKey wrongSecret = new JwtKey(null, JwtAlgorithm.HS256, OTHER_SECRET);
        JwtKey wrongAlgorithm = new JwtKey(null, JwtAlgorithm.HS512, OTHER_SECRET);
        JwtKey rightKey = new JwtKey(null, JwtAlgorithm.HS256, SECRET);
        JwtKeyResolver resolver = new JwtKeyResolver() {
            @Override
            public JwtKey signingKey(JwtAlgorithm algorithm, String keyId) {
                return null;
            }

            @Override
            public List<JwtKey> verificationKeys(JwtAlgorithm algorithm, String keyId) {
                return List.of(wrongSecret, wrongAlgorithm, rightKey);
            }
        };
        NimbusJwtProcessor verifier = NimbusJwtProcessor.builder(resolver)
                .defaultPolicy(policyBuilder().build())
                .clock(CLOCK)
                .build();
        String token = hmacProcessor(new JwtKey(null, JwtAlgorithm.HS256, SECRET))
                .sign(claims(NOW.plusSeconds(600)));
        assertEquals("user-1", verifier.verify(token).subject());
    }

    @Test
    void unknownAlgorithmInHeaderIsRejected() {
        NimbusJwtProcessor processor = hmacProcessor(new JwtKey(null, JwtAlgorithm.HS256, SECRET));
        String token = rawToken("HS1");
        assertEquals(Reason.UNSUPPORTED_ALGORITHM, assertThrows(JwtVerificationException.class,
                () -> processor.verify(token)).reason());
        assertEquals(Reason.UNSUPPORTED_ALGORITHM, assertThrows(JwtVerificationException.class,
                () -> processor.peekHeader(token)).reason());
    }

    @Test
    void peekHeaderOnMalformedTokenIsRejected() {
        NimbusJwtProcessor processor = hmacProcessor(new JwtKey(null, JwtAlgorithm.HS256, SECRET));
        assertEquals(Reason.MALFORMED, assertThrows(JwtVerificationException.class,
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
        NimbusJwtProcessor processor = hmacProcessor(new JwtKey(null, JwtAlgorithm.HS256, SECRET));
        assertEquals("user-1", processor.verify(jwt.serialize()).subject());

        SignedJWT withoutSubject = new SignedJWT(new JWSHeader(com.nimbusds.jose.JWSAlgorithm.HS256),
                new JWTClaimsSet.Builder()
                        .issuer("xtoy")
                        .audience("app")
                        .expirationTime(Date.from(NOW.plusSeconds(600)))
                        .build());
        withoutSubject.sign(new MACSigner(SECRET));
        assertEquals(Reason.MISSING_CLAIM, assertThrows(JwtVerificationException.class,
                () -> processor.verify(withoutSubject.serialize())).reason());
    }

    @Test
    void nestedCustomClaimsRoundtripAsJsonTypes() {
        NimbusJwtProcessor processor = hmacProcessor(new JwtKey(null, JwtAlgorithm.HS256, SECRET));
        JwtClaims claims = JwtClaims.builder()
                .issuer("xtoy")
                .subject("user-1")
                .audience(List.of("app"))
                .expiresAt(NOW.plusSeconds(600))
                .custom(Map.of(
                        "roles", List.of("admin", "ops"),
                        "meta", Map.of("region", "cn", "quota", 10)))
                .build();
        JwtClaims decoded = processor.verify(processor.sign(claims));
        assertEquals(List.of("admin", "ops"), decoded.claim("roles", List.class).orElseThrow());
        assertEquals(Map.of("region", "cn", "quota", 10L), decoded.claim("meta", Map.class).orElseThrow());
    }

    @Test
    void policyWithoutIssuerAndAudienceSkipsThoseChecks() {
        NimbusJwtProcessor processor = hmacProcessor(new JwtKey(null, JwtAlgorithm.HS256, SECRET));
        JwtClaims other = JwtClaims.builder()
                .issuer("someone-else")
                .subject("user-1")
                .audience(List.of("other-app"))
                .expiresAt(NOW.plusSeconds(600))
                .build();
        String token = processor.sign(other);
        JwtVerificationPolicy permissive = JwtVerificationPolicy.builder()
                .allowedAlgorithms(Set.of(JwtAlgorithm.HS256))
                .build();
        JwtClaims decoded = processor.verify(token, permissive);
        assertEquals("someone-else", decoded.issuer());
        assertEquals(List.of("other-app"), decoded.audience());
    }

    @Test
    void signingWithUnknownKidFails() {
        NimbusJwtProcessor processor = NimbusJwtProcessor.builder(
                        StaticJwtKeyResolver.of(new JwtKey(null, JwtAlgorithm.HS256, SECRET)))
                .defaultAlgorithm(JwtAlgorithm.HS256)
                .clock(CLOCK)
                .build();
        assertThrows(JwtException.class, () -> processor.sign(
                new JwtHeader(JwtAlgorithm.HS256, "missing"), claims(NOW.plusSeconds(600))));
    }

    @Test
    void wrongKeyMaterialTypeIsReportedAsJwtException() throws Exception {
        KeyPair rsa = generate("RSA", null);
        NimbusJwtProcessor signer = hmacProcessor(new JwtKey(null, JwtAlgorithm.HS256, SECRET));
        String token = signer.sign(claims(NOW.plusSeconds(600)));

        NimbusJwtProcessor misconfiguredSigner = NimbusJwtProcessor.builder(
                        StaticJwtKeyResolver.of(new JwtKey(null, JwtAlgorithm.HS256, rsa.getPublic())))
                .defaultAlgorithm(JwtAlgorithm.HS256)
                .clock(CLOCK)
                .build();
        assertThrows(JwtException.class, () -> misconfiguredSigner.sign(claims(NOW.plusSeconds(600))));

        NimbusJwtProcessor misconfiguredVerifier = NimbusJwtProcessor.builder(
                        StaticJwtKeyResolver.of(new JwtKey(null, JwtAlgorithm.HS256, rsa.getPublic())))
                .defaultPolicy(policyBuilder().build())
                .clock(CLOCK)
                .build();
        assertThrows(JwtException.class, () -> misconfiguredVerifier.verify(token));
    }

    @Test
    void builderRejectsNullArguments() {
        assertThrows(NullPointerException.class, () -> NimbusJwtProcessor.builder(null));
        NimbusJwtProcessor.Builder builder = NimbusJwtProcessor.builder(
                StaticJwtKeyResolver.of(new JwtKey(null, JwtAlgorithm.HS256, SECRET)));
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
