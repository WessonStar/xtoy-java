package dev.xtoy.common.identifier;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class XUuidV4IdGeneratorTest {
    private static final XUuidV4IdGenerator GENERATOR = XUuidV4IdGenerator.standard();

    @Test
    void generateReturnsUuidV4() {
        String id = GENERATOR.generate();

        assertNotNull(id);
        assertEquals(36, id.length());
        UUID uuid = UUID.fromString(id);
        assertEquals(4, uuid.version());
        assertEquals(2, uuid.variant());
    }

    @Test
    void generateWithoutHyphen() {
        XUuidV4IdGenerator generator = XUuidV4IdGenerator.compact();

        String id = generator.generate();

        assertEquals(32, id.length());
        assertFalse(id.contains("-"));
        UUID uuid = UUID.fromString(id.replaceFirst(
                "(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5"));
        assertEquals(4, uuid.version());
        assertEquals(2, uuid.variant());
    }
}
