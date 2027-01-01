package dev.xtoy.common.identifier;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class XRandomIdGeneratorTest {

    @Test
    void generateWithDefaultAlphabet() {
        XRandomIdGenerator generator = new XRandomIdGenerator(8);

        String id = generator.generate();

        assertNotNull(id);
        assertEquals(8, id.length());
        assertTrue(id.chars().allMatch(c -> XRandomIdGenerator.DEFAULT_ALPHABET.indexOf(c) >= 0));
    }

    @Test
    void generateWithCustomAlphabet() {
        XRandomIdGenerator generator = new XRandomIdGenerator("ab", 4);

        for (int i = 0; i < 100; i++) {
            String id = generator.generate();
            assertEquals(4, id.length());
            assertTrue(id.chars().allMatch(c -> c == 'a' || c == 'b'));
        }
    }

    @Test
    void generateWithLargeSpace() {
        XRandomIdGenerator generator = new XRandomIdGenerator(20);

        assertEquals(20, generator.generate().length());
        assertEquals(10, generator.generateBatch(10).size());
    }

    @Test
    void generateBatchReturnsDistinctIds() {
        XRandomIdGenerator generator = new XRandomIdGenerator(16);

        List<String> ids = generator.generateBatch(500);

        assertEquals(500, ids.size());
        assertEquals(500, new HashSet<>(ids).size());
        for (String id : ids) {
            assertEquals(16, id.length());
            assertTrue(id.chars().allMatch(c -> XRandomIdGenerator.DEFAULT_ALPHABET.indexOf(c) >= 0));
        }
    }

    @Test
    void generateBatchCoversWholeSpace() {
        XRandomIdGenerator generator = new XRandomIdGenerator("ab", 2);

        List<String> ids = generator.generateBatch(4);

        assertEquals(Set.of("aa", "ab", "ba", "bb"), new HashSet<>(ids));
    }

    @Test
    void generateBatchWhenCountExceedsSpace() {
        XRandomIdGenerator generator = new XRandomIdGenerator("ab", 1);

        XIdGeneratorException exception = assertThrows(XIdGeneratorException.class,
                () -> generator.generateBatch(3));

        assertTrue(exception.getMessage().contains("space"));
    }

    @Test
    void generateBatchWhenCountNotPositive() {
        XRandomIdGenerator generator = new XRandomIdGenerator(8);

        assertThrows(IllegalArgumentException.class, () -> generator.generateBatch(0));
        assertThrows(IllegalArgumentException.class, () -> generator.generateBatch(-1));
    }

    @Test
    void generateBatchUsesCustomDedupeKey() {
        XRandomIdGenerator generator = new XRandomIdGenerator("ab", 2, id -> id.substring(0, 1));

        List<String> ids = generator.generateBatch(2);

        assertEquals(2, ids.size());
        assertEquals(2, ids.stream().map(id -> id.substring(0, 1)).distinct().count());
    }

    @Test
    void generateBatchWhenDedupeKeyCollapsesSpace() {
        XRandomIdGenerator generator = new XRandomIdGenerator("aA", 1, id -> id.toLowerCase(Locale.ROOT));

        assertThrows(XIdGeneratorException.class, () -> generator.generateBatch(2));
    }

    @Test
    void generateBatchWhenDedupeKeyReturnsNull() {
        XRandomIdGenerator generator = new XRandomIdGenerator("ab", 2, id -> null);

        assertThrows(IllegalArgumentException.class, () -> generator.generateBatch(1));
    }

    @Test
    void constructorRejectsInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> new XRandomIdGenerator(null, 8));
        assertThrows(IllegalArgumentException.class, () -> new XRandomIdGenerator("", 8));
        assertThrows(IllegalArgumentException.class, () -> new XRandomIdGenerator("aab", 8));
        assertThrows(IllegalArgumentException.class, () -> new XRandomIdGenerator("ab", 0));
        assertThrows(IllegalArgumentException.class, () -> new XRandomIdGenerator("ab", -1));
        assertThrows(IllegalArgumentException.class, () -> new XRandomIdGenerator("ab", 8, null));
    }
}
