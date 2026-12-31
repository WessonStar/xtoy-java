package dev.xtoy.common.security.jwt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class XJwtModelTest {

    @Test
    void headerDefaultsTypeToJwt() {
        assertEquals("JWT", new XJwtHeader(XJwtAlgorithm.HS256, null).type());
        assertEquals("JWT", new XJwtHeader(XJwtAlgorithm.HS256, "k1", null).type());
        assertEquals("at+jwt", new XJwtHeader(XJwtAlgorithm.HS256, "k1", "at+jwt").type());
    }

    @Test
    void headerRequiresAlgorithm() {
        assertThrows(NullPointerException.class, () -> new XJwtHeader(null, null));
        assertThrows(NullPointerException.class, () -> new XJwtHeader(null, null, "JWT"));
    }

    @Test
    void keyRequiresAlgorithmAndMaterial() {
        assertThrows(NullPointerException.class, () -> new XJwtKey("k1", null, null));
        assertThrows(NullPointerException.class, () -> new XJwtKey("k1", XJwtAlgorithm.HS256, null));
    }

    @Test
    void hmacAlgorithmsAreFlaggedAsSymmetric() {
        for (XJwtAlgorithm algorithm : XJwtAlgorithm.values()) {
            assertEquals(algorithm.name().startsWith("HS"), algorithm.isHmac(), algorithm.name());
        }
        assertEquals(13, XJwtAlgorithm.values().length);
    }
}
