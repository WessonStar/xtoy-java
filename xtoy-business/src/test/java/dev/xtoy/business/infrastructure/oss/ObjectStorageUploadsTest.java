package dev.xtoy.business.infrastructure.oss;

import dev.xtoy.business.infrastructure.oss.exception.ObjectStorageProviderException;
import dev.xtoy.business.infrastructure.oss.model.ObjectMetadata;
import dev.xtoy.business.infrastructure.oss.model.PresignedRequest;
import dev.xtoy.business.infrastructure.oss.model.PutObjectRequest;
import dev.xtoy.business.infrastructure.oss.model.StoredObject;
import dev.xtoy.common.io.content.XOpenedContent;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ObjectStorageUploadsTest {
    private static final byte[] DATA = {0, 1, 2, (byte) 255};
    private static final Path FILE = Path.of("source.bin");
    private static final URI URL = URI.create("https://files.example.test/source.bin?signature=a%2Bb");

    private final RecordingGateway gateway = new RecordingGateway();

    @Test
    void putFileForwardsPathAndUploadsContent() throws IOException {
        var content = new MemoryContent();
        var uploads = new ObjectStorageUploads(gateway, path -> {
            assertEquals(FILE, path);
            return content.open("application/x-test");
        }, uri -> {
            throw new AssertionError("Unexpected URL source");
        });

        uploads.putFile("local/source.bin", FILE);

        assertUpload("local/source.bin", "application/x-test");
        content.assertReleased();
    }

    @Test
    void putFromUrlForwardsUrlAndUploadsContent() throws IOException {
        var content = new MemoryContent();
        var uploads = new ObjectStorageUploads(gateway, path -> {
            throw new AssertionError("Unexpected file source");
        }, uri -> {
            assertEquals(URL, uri);
            return content.open(null);
        });

        uploads.putFromUrl("remote/source.bin", URL);

        assertUpload("remote/source.bin", "application/octet-stream");
        content.assertReleased();
    }

    @Test
    void putAcceptsCustomSourceAndReleasesContent() throws IOException {
        var content = new MemoryContent();
        var uploads = new ObjectStorageUploads(gateway, path -> {
            throw new AssertionError("Unexpected file source");
        }, uri -> {
            throw new AssertionError("Unexpected URL source");
        });

        uploads.put("custom/key", (Integer location) -> {
            assertEquals(42, location.intValue());
            return content.open("application/x-test");
        }, 42);

        assertUpload("custom/key", "application/x-test");
        content.assertReleased();
    }

    @Test
    void propagatesFileSourceFailureWithoutCallingGateway() {
        var failure = new NoSuchFileException(FILE.toString());
        var uploads = new ObjectStorageUploads(gateway, path -> {
            throw failure;
        }, uri -> {
            throw new AssertionError("Unexpected URL source");
        });

        assertSame(failure, assertThrows(NoSuchFileException.class, () -> uploads.putFile("key", FILE)));
        assertNull(gateway.request);
    }

    @Test
    void propagatesUrlSourceFailureWithoutCallingGateway() {
        var failure = new InterruptedIOException("download interrupted");
        var uploads = new ObjectStorageUploads(gateway, path -> {
            throw new AssertionError("Unexpected file source");
        }, uri -> {
            throw failure;
        });

        assertSame(failure, assertThrows(InterruptedIOException.class, () -> uploads.putFromUrl("key", URL)));
        assertNull(gateway.request);
    }

    @Test
    void rejectsEmptyKeyBeforeOpeningSource() {
        var uploads = new ObjectStorageUploads(gateway, path -> {
            throw new AssertionError("Unexpected file source");
        }, uri -> {
            throw new AssertionError("Unexpected URL source");
        });

        assertThrows(IllegalArgumentException.class, () -> uploads.putFile("", FILE));
        assertNull(gateway.request);
    }

    @Test
    void releasesContentWhenGatewayFails() {
        var content = new MemoryContent();
        var uploads = new ObjectStorageUploads(gateway, path -> {
            throw new AssertionError("Unexpected file source");
        }, uri -> content.open("application/x-test"));
        gateway.failure = new ObjectStorageProviderException("Unavailable", "storage failed", null);

        assertSame(gateway.failure, assertThrows(ObjectStorageProviderException.class,
                () -> uploads.putFromUrl("key", URL)));
        content.assertReleased();
    }

    private void assertUpload(String key, String contentType) {
        assertEquals(key, gateway.request.getKey());
        assertEquals(DATA.length, gateway.request.getContentLength());
        assertEquals(contentType, gateway.request.getContentType());
        assertEquals(Map.of(), gateway.request.getMetadata());
        assertArrayEquals(DATA, gateway.body);
    }

    private static final class MemoryContent {
        private int closeCalls;
        private int cleanupCalls;

        private XOpenedContent open(String contentType) {
            var body = new ByteArrayInputStream(DATA) {
                @Override
                public void close() {
                    closeCalls++;
                }
            };
            return new XOpenedContent(body, DATA.length, contentType, () -> {
                assertEquals(1, closeCalls);
                cleanupCalls++;
            });
        }

        private void assertReleased() {
            assertEquals(1, closeCalls);
            assertEquals(1, cleanupCalls);
        }
    }

    private static final class RecordingGateway implements ObjectStorageGateway {
        private PutObjectRequest request;
        private byte[] body;
        private ObjectStorageProviderException failure;

        @Override
        public void putObject(PutObjectRequest request) {
            this.request = request;
            if (failure != null) {
                throw failure;
            }
            try {
                body = request.getBody().readAllBytes();
            } catch (IOException exception) {
                throw new UncheckedIOException(exception);
            }
        }

        @Override
        public String getGatewayId() {
            return "test";
        }

        @Override
        public Optional<StoredObject> getObject(String key) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<ObjectMetadata> headObject(String key) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void deleteObject(String key) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void copyObject(String sourceKey, String targetKey) {
            throw new UnsupportedOperationException();
        }

        @Override
        public PresignedRequest presignGetObject(String key, Duration validity, String downloadFilename) {
            throw new UnsupportedOperationException();
        }

        @Override
        public PresignedRequest presignPutObject(String key, Duration validity) {
            throw new UnsupportedOperationException();
        }
    }
}
