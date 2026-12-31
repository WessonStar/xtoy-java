package dev.xtoy.common.security.jwt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class JwtModelTest {

    @Test
    void headerDefaultsTypeToJwt() {
        assertEquals("JWT", new JwtHeader(JwtAlgorithm.HS256, null).type());
        assertEquals("JWT", new JwtHeader(JwtAlgorithm.HS256, "k1", null).type());
        assertEquals("at+jwt", new JwtHeader(JwtAlgorithm.HS256, "k1", "at+jwt").type());
    }

    @Test
    void headerRequiresAlgorithm() {
        assertThrows(NullPointerException.class, () -> new JwtHeader(null, null));
        assertThrows(NullPointerException.class, () -> new JwtHeader(null, null, "JWT"));
    }

    @Test
    void keyRequiresAlgorithmAndMaterial() {
        assertThrows(NullPointerException.class, () -> new JwtKey("k1", null, null));
        assertThrows(NullPointerException.class, () -> new JwtKey("k1", JwtAlgorithm.HS256, null));
    }

    @Test
    void hmacAlgorithmsAreFlaggedAsSymmetric() {
        for (JwtAlgorithm algorithm : JwtAlgorithm.values()) {
            assertEquals(algorithm.name().startsWith("HS"), algorithm.isHmac(), algorithm.name());
        }
        assertEquals(13, JwtAlgorithm.values().length);
    }
}
