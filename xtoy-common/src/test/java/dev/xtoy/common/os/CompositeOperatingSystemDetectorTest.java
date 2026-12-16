package dev.xtoy.common.os;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class CompositeOperatingSystemDetectorTest {
    @Test
    void returnsFirstRecognizedResultAndSkipsLaterDetectors() {
        OperatingSystemInfo unknown = OperatingSystemInfo.of(OperatingSystem.OTHER, "Unknown", "first");
        OperatingSystemInfo linux = OperatingSystemInfo.of(OperatingSystem.LINUX, "Linux", "third");
        OperatingSystemDetector detector = new CompositeOperatingSystemDetector(List.of(
                () -> Optional.of(unknown),
                Optional::empty,
                () -> Optional.of(linux),
                () -> fail("A later detector should not run")
        ));

        assertSame(linux, detector.detect().orElseThrow());
    }

    @Test
    void returnsFirstUnknownResultWhenNoSourceRecognizesTheSystem() {
        OperatingSystemInfo first = OperatingSystemInfo.of(OperatingSystem.OTHER, "FreeBSD", "first");
        OperatingSystemInfo second = OperatingSystemInfo.of(OperatingSystem.OTHER, "OpenBSD", "second");
        OperatingSystemDetector detector = new CompositeOperatingSystemDetector(List.of(
                Optional::empty, () -> Optional.of(first), () -> Optional.of(second)
        ));

        assertSame(first, detector.detect().orElseThrow());
    }

    @Test
    void returnsEmptyWhenAllSourcesHaveNoResult() {
        OperatingSystemDetector detector = new CompositeOperatingSystemDetector(List.of(Optional::empty, Optional::empty));

        assertTrue(detector.detect().isEmpty());
    }

    @Test
    void propagatesDetectorFailure() {
        IllegalStateException failure = new IllegalStateException("Detection failed");
        OperatingSystemDetector detector = new CompositeOperatingSystemDetector(List.of(Optional::empty, () -> {
            throw failure;
        }));

        assertSame(failure, assertThrows(IllegalStateException.class, detector::detect));
    }
}
