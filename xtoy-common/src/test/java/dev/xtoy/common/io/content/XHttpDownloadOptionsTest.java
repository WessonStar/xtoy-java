package dev.xtoy.common.io.content;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XHttpDownloadOptionsTest {
    private static final URI SOURCE = URI.create("https://files.example.com/object");
    private static final URI OTHER_SOURCE = URI.create("http://other.example.com/file");

    @Test
    void defaultsLimitDownloadsAndAllowSources() {
        var options = XHttpDownloadOptions.builder().build();

        assertEquals(32L * 1024 * 1024, options.getMaxDownloadBytes());
        assertEquals(Duration.ofSeconds(30), options.getDownloadTimeout());
        assertEquals(5, options.getMaxRedirects());
        assertTrue(options.getAllowedSource().test(SOURCE));
        assertTrue(options.getAllowedSource().test(OTHER_SOURCE));
    }

    @Test
    void overridingOnlySourceKeepsDefaultLimits() {
        var defaults = XHttpDownloadOptions.builder().build();
        var options = XHttpDownloadOptions.builder().allowedSource(SOURCE::equals).build();

        assertEquals(defaults.getMaxDownloadBytes(), options.getMaxDownloadBytes());
        assertEquals(defaults.getDownloadTimeout(), options.getDownloadTimeout());
        assertEquals(defaults.getMaxRedirects(), options.getMaxRedirects());
        assertTrue(options.getAllowedSource().test(SOURCE));
        assertFalse(options.getAllowedSource().test(OTHER_SOURCE));
    }

    @Test
    void rejectsInvalidOverrides() {
        assertThrows(IllegalArgumentException.class,
                () -> XHttpDownloadOptions.builder().maxRedirects(-1).build());
        assertThrows(IllegalArgumentException.class,
                () -> XHttpDownloadOptions.builder().maxDownloadBytes(0).build());
        assertThrows(IllegalArgumentException.class,
                () -> XHttpDownloadOptions.builder().downloadTimeout(Duration.ZERO).build());
        assertThrows(NullPointerException.class,
                () -> XHttpDownloadOptions.builder().allowedSource(null).build());
    }
}
