package dev.xtoy.common.net;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class XUrlUtilsTest {
    @ParameterizedTest
    @CsvSource({
            "https://example.com/a%2fb%3F%23?x=1#top, https://example.com/a%2fb%3F%23",
            "https://example.com/a%2Fb, https://example.com/a%2Fb",
            "../a%20b?, ../a%20b",
            "//example.com/a#part?value, //example.com/a",
            "file:///tmp/a%20b?#, file:///tmp/a%20b",
            "urn:example:a?b#part, urn:example:a?b",
            "?x=1#top, ''"
    })
    void removesQueryAndFragmentWhilePreservingOriginalSpelling(String url, String expected) {
        assertEquals(expected, XUrlUtils.getBaseUrl(url));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  \t", "https://example.com/a b", "https://example.com/a?bad=%ZZ"})
    void returnsEmptyForBlankOrInvalidInput(String url) {
        assertEquals("", XUrlUtils.getBaseUrl(url));
    }
}
