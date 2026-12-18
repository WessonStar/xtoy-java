package dev.xtoy.common.os;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XJvmOperatingSystemDetectorTest {
    @ParameterizedTest
    @CsvSource({
            "Windows 11, WINDOWS",
            "linux, LINUX",
            "Mac OS X, MACOS",
            "Darwin, MACOS",
            "FreeBSD, OTHER",
            "'  WINDOWS 11  ', WINDOWS"
    })
    void classifiesNameAndPreservesSource(String rawName, XOperatingSystem expected) {
        XOperatingSystemInfo result = XJvmOperatingSystemDetector.fromName(rawName).orElseThrow();

        assertEquals(expected, result.operatingSystem());
        assertEquals(rawName, result.rawName());
        assertEquals("os.name", result.source());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  \t"})
    void returnsEmptyWhenNameIsBlank(String rawName) {
        assertTrue(XJvmOperatingSystemDetector.fromName(rawName).isEmpty());
    }
}
