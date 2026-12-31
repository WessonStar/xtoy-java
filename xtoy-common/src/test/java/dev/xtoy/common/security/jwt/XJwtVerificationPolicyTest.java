package dev.xtoy.common.security.jwt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class XJwtVerificationPolicyTest {

    @Test
    void algorithmWhitelistIsRequired() {
        assertThrows(IllegalArgumentException.class, () -> XJwtVerificationPolicy.builder().build());
        assertThrows(IllegalArgumentException.class,
                () -> XJwtVerificationPolicy.builder().allowedAlgorithms(Set.of()).build());
    }

    @Test
    void defaultClockSkewIsSixtySeconds() {
        XJwtVerificationPolicy policy = XJwtVerificationPolicy.builder()
                .allowedAlgorithms(Set.of(XJwtAlgorithm.HS256))
                .build();
        assertEquals(Duration.ofSeconds(60), policy.clockSkew());
    }

    @Test
    void negativeClockSkewIsRejectedButZeroIsAllowed() {
        assertThrows(IllegalArgumentException.class, () -> XJwtVerificationPolicy.builder()
                .allowedAlgorithms(Set.of(XJwtAlgorithm.HS256))
                .clockSkew(Duration.ofSeconds(-1))
                .build());
        XJwtVerificationPolicy zeroSkew = XJwtVerificationPolicy.builder()
                .allowedAlgorithms(Set.of(XJwtAlgorithm.HS256))
                .clockSkew(Duration.ZERO)
                .build();
        assertEquals(Duration.ZERO, zeroSkew.clockSkew());
    }

    @Test
    void allowedAlgorithmsAreDefensivelyCopied() {
        Set<XJwtAlgorithm> allowed = new HashSet<>(Set.of(XJwtAlgorithm.HS256));
        XJwtVerificationPolicy policy = XJwtVerificationPolicy.builder().allowedAlgorithms(allowed).build();
        allowed.add(XJwtAlgorithm.RS256);
        assertEquals(Set.of(XJwtAlgorithm.HS256), policy.allowedAlgorithms());
        assertThrows(UnsupportedOperationException.class,
                () -> policy.allowedAlgorithms().add(XJwtAlgorithm.ES256));
    }

    @Test
    void optionalChecksCanBeDisabledByNull() {
        XJwtVerificationPolicy policy = XJwtVerificationPolicy.builder()
                .allowedAlgorithms(Set.of(XJwtAlgorithm.HS256))
                .expectedIssuer(null)
                .expectedAudience(null)
                .build();
        assertNull(policy.expectedIssuer());
        assertNull(policy.expectedAudience());
        assertTrue(policy.allowedAlgorithms().contains(XJwtAlgorithm.HS256));
    }
}
