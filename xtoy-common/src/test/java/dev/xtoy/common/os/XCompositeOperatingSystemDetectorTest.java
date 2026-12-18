package dev.xtoy.common.os;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class XCompositeOperatingSystemDetectorTest {
    @Test
    void returnsFirstRecognizedResultAndSkipsLaterDetectors() {
        XOperatingSystemInfo unknown = XOperatingSystemInfo.of(XOperatingSystem.OTHER, "Unknown", "first");
        XOperatingSystemInfo linux = XOperatingSystemInfo.of(XOperatingSystem.LINUX, "Linux", "third");
        XOperatingSystemDetector detector = new XCompositeOperatingSystemDetector(List.of(
                () -> Optional.of(unknown),
                Optional::empty,
                () -> Optional.of(linux),
                () -> fail("A later detector should not run")
        ));

        assertSame(linux, detector.detect().orElseThrow());
    }

    @Test
    void returnsFirstUnknownResultWhenNoSourceRecognizesTheSystem() {
        XOperatingSystemInfo first = XOperatingSystemInfo.of(XOperatingSystem.OTHER, "FreeBSD", "first");
        XOperatingSystemInfo second = XOperatingSystemInfo.of(XOperatingSystem.OTHER, "OpenBSD", "second");
        XOperatingSystemDetector detector = new XCompositeOperatingSystemDetector(List.of(
                Optional::empty, () -> Optional.of(first), () -> Optional.of(second)
        ));

        assertSame(first, detector.detect().orElseThrow());
    }

    @Test
    void returnsEmptyWhenAllSourcesHaveNoResult() {
        XOperatingSystemDetector detector = new XCompositeOperatingSystemDetector(List.of(Optional::empty, Optional::empty));

        assertTrue(detector.detect().isEmpty());
    }

    @Test
    void propagatesDetectorFailure() {
        IllegalStateException failure = new IllegalStateException("Detection failed");
        XOperatingSystemDetector detector = new XCompositeOperatingSystemDetector(List.of(Optional::empty, () -> {
            throw failure;
        }));

        assertSame(failure, assertThrows(IllegalStateException.class, detector::detect));
    }
}
