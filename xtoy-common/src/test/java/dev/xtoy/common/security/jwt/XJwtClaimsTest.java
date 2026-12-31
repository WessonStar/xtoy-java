package dev.xtoy.common.security.jwt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class XJwtClaimsTest {

    private static final Instant EXP = Instant.parse("2026-01-01T01:00:00Z");

    private static XJwtClaims.XJwtClaimsBuilder base() {
        return XJwtClaims.builder().subject("user-1").expiresAt(EXP);
    }

    @Test
    void minimalClaimsUseEmptyCollectionsAndNulls() {
        XJwtClaims claims = base().build();
        assertEquals(List.of(), claims.audience());
        assertTrue(claims.custom().isEmpty());
        assertNull(claims.issuer());
        assertNull(claims.issuedAt());
        assertNull(claims.notBefore());
        assertNull(claims.jwtId());
    }

    @Test
    void subjectAndExpirationAreRequired() {
        assertThrows(NullPointerException.class, () -> XJwtClaims.builder().expiresAt(EXP).build());
        assertThrows(NullPointerException.class, () -> XJwtClaims.builder().subject("user-1").build());
    }

    @Test
    void audienceIsDefensivelyCopiedAndRejectsNullElement() {
        List<String> audience = new ArrayList<>(List.of("app"));
        XJwtClaims claims = base().audience(audience).build();
        audience.add("web");
        assertEquals(List.of("app"), claims.audience());
        assertThrows(UnsupportedOperationException.class, () -> claims.audience().add("x"));

        assertThrows(NullPointerException.class,
                () -> base().audience(Arrays.asList("app", null)).build());
    }

    @Test
    void customClaimsAreDefensivelyCopiedAndUnmodifiable() {
        Map<String, Object> custom = new HashMap<>();
        custom.put("tenant", "t1");
        XJwtClaims claims = base().custom(custom).build();
        custom.put("tenant", "t2");
        assertEquals("t1", claims.custom().get("tenant"));
        assertThrows(UnsupportedOperationException.class, () -> claims.custom().put("a", "b"));
    }

    @Test
    void nullCustomValueIsAllowedAndTreatedAsAbsent() {
        Map<String, Object> custom = new HashMap<>();
        custom.put("tenant", null);
        XJwtClaims claims = base().custom(custom).build();
        assertTrue(claims.claim("tenant").isEmpty());
        assertTrue(claims.claim("tenant", String.class).isEmpty());
    }

    @Test
    void customClaimMustNotShadowAnyRegisteredName() {
        for (String name : List.of("iss", "sub", "aud", "exp", "nbf", "iat", "jti")) {
            assertThrows(IllegalArgumentException.class,
                    () -> base().custom(Map.of(name, "x")).build(), name);
        }
    }

    @Test
    void claimLookupReturnsTypedValueOnlyWhenTypeMatches() {
        XJwtClaims claims = base().custom(Map.of("tenant", "t1", "level", 3L)).build();
        assertEquals("t1", claims.claim("tenant").orElseThrow());
        assertEquals("t1", claims.claim("tenant", String.class).orElseThrow());
        assertEquals(3L, claims.claim("level", Long.class).orElseThrow());
        assertTrue(claims.claim("level", Integer.class).isEmpty());
        assertTrue(claims.claim("missing", String.class).isEmpty());
    }
}
