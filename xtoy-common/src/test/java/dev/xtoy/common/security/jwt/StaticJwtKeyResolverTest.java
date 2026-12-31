package dev.xtoy.common.security.jwt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;

class StaticJwtKeyResolverTest {

    private static final SecretKey SECRET = secret("0123456789abcdef0123456789abcdef");
    private static final SecretKey OTHER = secret("fedcba9876543210fedcba9876543210");

    private static SecretKey secret(String value) {
        return new SecretKeySpec(value.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    private static JwtKey hmac(String kid, SecretKey secret) {
        return new JwtKey(kid, JwtAlgorithm.HS256, secret);
    }

    @Test
    void buildWithoutAnyKeyFails() {
        assertThrows(IllegalStateException.class, () -> StaticJwtKeyResolver.builder().build());
    }

    @Test
    void keyedKeyRequiresKeyId() {
        assertThrows(IllegalArgumentException.class,
                () -> StaticJwtKeyResolver.builder().key(hmac(null, SECRET)));
    }

    @Test
    void nullArgumentsAreRejected() {
        assertThrows(NullPointerException.class, () -> StaticJwtKeyResolver.builder().defaultKey(null));
        assertThrows(NullPointerException.class, () -> StaticJwtKeyResolver.builder().key(null));
        assertThrows(NullPointerException.class, () -> StaticJwtKeyResolver.of(null));
    }

    @Test
    void singleDefaultKeyResolvesForBothSignAndVerify() {
        StaticJwtKeyResolver resolver = StaticJwtKeyResolver.of(hmac(null, SECRET));
        assertEquals(SECRET, resolver.signingKey(JwtAlgorithm.HS256, null).material());
        assertEquals(List.of(SECRET), resolver.verificationKeys(JwtAlgorithm.HS256, null).stream()
                .map(JwtKey::material).toList());
    }

    @Test
    void algorithmMismatchReturnsNothing() {
        StaticJwtKeyResolver resolver = StaticJwtKeyResolver.of(hmac(null, SECRET));
        assertNull(resolver.signingKey(JwtAlgorithm.HS512, null));
        assertTrue(resolver.verificationKeys(JwtAlgorithm.HS512, null).isEmpty());
    }

    @Test
    void unknownKidDoesNotFallBackToDefaultKey() {
        StaticJwtKeyResolver resolver = StaticJwtKeyResolver.builder()
                .defaultKey(hmac(null, SECRET))
                .key(hmac("k1", OTHER))
                .build();
        assertNull(resolver.signingKey(JwtAlgorithm.HS256, "unknown"));
        assertTrue(resolver.verificationKeys(JwtAlgorithm.HS256, "unknown").isEmpty());
    }

    @Test
    void knownKidMatchesOnlyThatKey() {
        StaticJwtKeyResolver resolver = StaticJwtKeyResolver.builder()
                .defaultKey(hmac(null, SECRET))
                .key(hmac("k1", OTHER))
                .build();
        assertEquals(OTHER, resolver.signingKey(JwtAlgorithm.HS256, "k1").material());
        List<JwtKey> keys = resolver.verificationKeys(JwtAlgorithm.HS256, "k1");
        assertEquals(1, keys.size());
        assertEquals("k1", keys.get(0).keyId());
    }

    @Test
    void keyedKeyWithMismatchedAlgorithmIsNotResolved() {
        StaticJwtKeyResolver resolver = StaticJwtKeyResolver.builder()
                .key(new JwtKey("k1", JwtAlgorithm.HS256, SECRET))
                .build();
        assertNull(resolver.signingKey(JwtAlgorithm.HS512, "k1"));
        assertTrue(resolver.verificationKeys(JwtAlgorithm.HS512, "k1").isEmpty());
    }

    @Test
    void withoutDefaultKeyFallsBackToAllKeyedKeysOfSameAlgorithm() {
        JwtKey first = hmac("k1", SECRET);
        JwtKey second = hmac("k2", OTHER);
        JwtKey otherAlgorithm = new JwtKey("k3", JwtAlgorithm.HS512, SECRET);
        StaticJwtKeyResolver resolver = StaticJwtKeyResolver.builder()
                .key(first)
                .key(second)
                .key(otherAlgorithm)
                .build();
        List<JwtKey> keys = resolver.verificationKeys(JwtAlgorithm.HS256, null);
        assertEquals(2, keys.size());
        assertTrue(keys.containsAll(List.of(first, second)));
        assertEquals(List.of(otherAlgorithm), resolver.verificationKeys(JwtAlgorithm.HS512, null));
    }

    @Test
    void laterKeyWithSameKidOverridesEarlier() {
        StaticJwtKeyResolver resolver = StaticJwtKeyResolver.builder()
                .key(hmac("k1", SECRET))
                .key(hmac("k1", OTHER))
                .build();
        assertEquals(OTHER, resolver.signingKey(JwtAlgorithm.HS256, "k1").material());
        assertEquals(1, resolver.verificationKeys(JwtAlgorithm.HS256, "k1").size());
        assertNotNull(resolver.verificationKeys(JwtAlgorithm.HS256, "k1").get(0));
    }
}
