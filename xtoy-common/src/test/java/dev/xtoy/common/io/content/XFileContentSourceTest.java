package dev.xtoy.common.io.content;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class XFileContentSourceTest {
    private final XFileContentSource source = new XFileContentSource();

    @Test
    void opensFileWithLengthAndContentTypeAndClosesStream() throws IOException {
        byte[] expected = {0, 1, (byte) 255};
        Path file = Path.of("source.txt");
        var channel = mock(FileChannel.class);
        when(channel.size()).thenReturn((long) expected.length);
        when(channel.read(any(ByteBuffer.class))).thenAnswer(invocation -> {
            invocation.<ByteBuffer>getArgument(0).put(expected);
            return expected.length;
        }).thenReturn(-1);

        try (var files = mockStatic(Files.class);
             var channels = mockStatic(FileChannel.class)) {
            files.when(() -> Files.probeContentType(file)).thenReturn("text/plain");
            channels.when(() -> FileChannel.open(file, StandardOpenOption.READ)).thenReturn(channel);

            try (XOpenedContent content = source.open(file)) {
                assertEquals(expected.length, content.contentLength());
                assertEquals("text/plain", content.contentType());
                assertArrayEquals(expected, content.body().readAllBytes());
            }
            verify(channel).close();
        }
    }

    @Test
    void reportsMissingFile() {
        Path missing = Path.of("missing.txt");
        var failure = new NoSuchFileException(missing.toString());
        try (var files = mockStatic(Files.class);
             var channels = mockStatic(FileChannel.class)) {
            files.when(() -> Files.probeContentType(missing)).thenReturn("text/plain");
            channels.when(() -> FileChannel.open(missing, StandardOpenOption.READ)).thenThrow(failure);

            assertSame(failure, assertThrows(NoSuchFileException.class, () -> source.open(missing)));
        }
    }
}
