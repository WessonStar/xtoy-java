package dev.xtoy.common.os;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JvmOperatingSystemDetectorTest {
    @ParameterizedTest
    @CsvSource({
            "Windows 11, WINDOWS",
            "linux, LINUX",
            "Mac OS X, MACOS",
            "Darwin, MACOS",
            "FreeBSD, OTHER",
            "'  WINDOWS 11  ', WINDOWS"
    })
    void classifiesNameAndPreservesSource(String rawName, OperatingSystem expected) {
        OperatingSystemInfo result = JvmOperatingSystemDetector.fromName(rawName).orElseThrow();

        assertEquals(expected, result.operatingSystem());
        assertEquals(rawName, result.rawName());
        assertEquals("os.name", result.source());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  \t"})
    void returnsEmptyWhenNameIsBlank(String rawName) {
        assertTrue(JvmOperatingSystemDetector.fromName(rawName).isEmpty());
    }
}
