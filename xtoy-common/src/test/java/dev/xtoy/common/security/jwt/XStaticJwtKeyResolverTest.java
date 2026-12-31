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

class XStaticJwtKeyResolverTest {

    private static final SecretKey SECRET = secret("0123456789abcdef0123456789abcdef");
    private static final SecretKey OTHER = secret("fedcba9876543210fedcba9876543210");

    private static SecretKey secret(String value) {
        return new SecretKeySpec(value.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    private static XJwtKey hmac(String kid, SecretKey secret) {
        return new XJwtKey(kid, XJwtAlgorithm.HS256, secret);
    }

    @Test
    void buildWithoutAnyKeyFails() {
        assertThrows(IllegalStateException.class, () -> XStaticJwtKeyResolver.builder().build());
    }

    @Test
    void keyedKeyRequiresKeyId() {
        assertThrows(IllegalArgumentException.class,
                () -> XStaticJwtKeyResolver.builder().key(hmac(null, SECRET)));
    }

    @Test
    void nullArgumentsAreRejected() {
        assertThrows(NullPointerException.class, () -> XStaticJwtKeyResolver.builder().defaultKey(null));
        assertThrows(NullPointerException.class, () -> XStaticJwtKeyResolver.builder().key(null));
        assertThrows(NullPointerException.class, () -> XStaticJwtKeyResolver.of(null));
    }

    @Test
    void singleDefaultKeyResolvesForBothSignAndVerify() {
        XStaticJwtKeyResolver resolver = XStaticJwtKeyResolver.of(hmac(null, SECRET));
        assertEquals(SECRET, resolver.signingKey(XJwtAlgorithm.HS256, null).material());
        assertEquals(List.of(SECRET), resolver.verificationKeys(XJwtAlgorithm.HS256, null).stream()
                .map(XJwtKey::material).toList());
    }

    @Test
    void algorithmMismatchReturnsNothing() {
        XStaticJwtKeyResolver resolver = XStaticJwtKeyResolver.of(hmac(null, SECRET));
        assertNull(resolver.signingKey(XJwtAlgorithm.HS512, null));
        assertTrue(resolver.verificationKeys(XJwtAlgorithm.HS512, null).isEmpty());
    }

    @Test
    void unknownKidDoesNotFallBackToDefaultKey() {
        XStaticJwtKeyResolver resolver = XStaticJwtKeyResolver.builder()
                .defaultKey(hmac(null, SECRET))
                .key(hmac("k1", OTHER))
                .build();
        assertNull(resolver.signingKey(XJwtAlgorithm.HS256, "unknown"));
        assertTrue(resolver.verificationKeys(XJwtAlgorithm.HS256, "unknown").isEmpty());
    }

    @Test
    void knownKidMatchesOnlyThatKey() {
        XStaticJwtKeyResolver resolver = XStaticJwtKeyResolver.builder()
                .defaultKey(hmac(null, SECRET))
                .key(hmac("k1", OTHER))
                .build();
        assertEquals(OTHER, resolver.signingKey(XJwtAlgorithm.HS256, "k1").material());
        List<XJwtKey> keys = resolver.verificationKeys(XJwtAlgorithm.HS256, "k1");
        assertEquals(1, keys.size());
        assertEquals("k1", keys.get(0).keyId());
    }

    @Test
    void keyedKeyWithMismatchedAlgorithmIsNotResolved() {
        XStaticJwtKeyResolver resolver = XStaticJwtKeyResolver.builder()
                .key(new XJwtKey("k1", XJwtAlgorithm.HS256, SECRET))
                .build();
        assertNull(resolver.signingKey(XJwtAlgorithm.HS512, "k1"));
        assertTrue(resolver.verificationKeys(XJwtAlgorithm.HS512, "k1").isEmpty());
    }

    @Test
    void withoutDefaultKeyFallsBackToAllKeyedKeysOfSameAlgorithm() {
        XJwtKey first = hmac("k1", SECRET);
        XJwtKey second = hmac("k2", OTHER);
        XJwtKey otherAlgorithm = new XJwtKey("k3", XJwtAlgorithm.HS512, SECRET);
        XStaticJwtKeyResolver resolver = XStaticJwtKeyResolver.builder()
                .key(first)
                .key(second)
                .key(otherAlgorithm)
                .build();
        List<XJwtKey> keys = resolver.verificationKeys(XJwtAlgorithm.HS256, null);
        assertEquals(2, keys.size());
        assertTrue(keys.containsAll(List.of(first, second)));
        assertEquals(List.of(otherAlgorithm), resolver.verificationKeys(XJwtAlgorithm.HS512, null));
    }

    @Test
    void laterKeyWithSameKidOverridesEarlier() {
        XStaticJwtKeyResolver resolver = XStaticJwtKeyResolver.builder()
                .key(hmac("k1", SECRET))
                .key(hmac("k1", OTHER))
                .build();
        assertEquals(OTHER, resolver.signingKey(XJwtAlgorithm.HS256, "k1").material());
        assertEquals(1, resolver.verificationKeys(XJwtAlgorithm.HS256, "k1").size());
        assertNotNull(resolver.verificationKeys(XJwtAlgorithm.HS256, "k1").get(0));
    }
}
