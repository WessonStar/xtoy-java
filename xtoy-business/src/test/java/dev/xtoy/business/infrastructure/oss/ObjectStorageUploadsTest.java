package dev.xtoy.business.infrastructure.oss;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import dev.xtoy.common.io.content.XFileContentSource;
import dev.xtoy.common.io.content.XHttpContentSource;
import dev.xtoy.common.io.content.XHttpDownloadOptions;
import dev.xtoy.common.io.content.XOpenedContent;
import dev.xtoy.business.infrastructure.oss.exception.ObjectStorageProviderException;
import dev.xtoy.business.infrastructure.oss.model.ObjectMetadata;
import dev.xtoy.business.infrastructure.oss.model.PresignedRequest;
import dev.xtoy.business.infrastructure.oss.model.PutObjectRequest;
import dev.xtoy.business.infrastructure.oss.model.StoredObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpTimeoutException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ObjectStorageUploadsTest {
    private static final byte[] DATA = {0, 1, 2, (byte) 255};
    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private final RecordingGateway gateway = new RecordingGateway();
    private HttpClient client;
    private HttpServer server;

    @Test
    void uploadsFromCustomContentSourceAndReleasesIt() throws IOException {
        AtomicBoolean released = new AtomicBoolean();

        uploads(DATA.length).put("custom/key", (byte[] bytes) ->
                new XOpenedContent(new ByteArrayInputStream(bytes), bytes.length,
                        "application/x-test", () -> released.set(true)), DATA);

        assertUpload("custom/key");
        assertTrue(released.get());
    }

    @BeforeEach
    void setUp() throws IOException {
        client = HttpClient.newHttpClient();
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
        client.close();
    }

    @Test
    void uploadsLocalFileAndClosesBody() throws IOException {
        Path source = Files.createTempFile("object-storage-source-", ".bin");
        try {
            Files.write(source, DATA);

            uploads(DATA.length).putFile("local/source.bin", source);

            assertUpload("local/source.bin");
            assertThrows(IOException.class, gateway.request.getBody()::read);
        } finally {
            Files.deleteIfExists(source);
        }
    }

    @Test
    void missingFileDoesNotReachGateway() throws IOException {
        Path missing = Files.createTempFile("object-storage-missing-", ".bin");
        Files.delete(missing);

        assertThrows(IOException.class, () -> uploads(DATA.length).putFile("key", missing));
        assertNull(gateway.request);
    }

    @Test
    void uploadsChunkedResponseAndPreservesSignedQueryOnRedirect() throws Exception {
        String signedQuery = "signature=a%2Bb%2Fc&version=1";
        server.createContext("/download", exchange -> {
            String query = exchange.getRequestURI().getRawQuery();
            if (signedQuery.equals(query)) {
                sendContent(exchange);
            } else {
                try (exchange) {
                    exchange.getResponseHeaders().set("Location", "?" + signedQuery);
                    exchange.sendResponseHeaders(302, -1);
                }
            }
        });

        uploads(DATA.length).putFromUrl("remote/source.bin", url("/download"));

        assertUpload("remote/source.bin");
        assertEquals("application/x-test", gateway.request.getContentType());
        assertThrows(IOException.class, gateway.request.getBody()::read);
    }

    @Test
    void oversizedDownloadDoesNotReachGateway() {
        server.createContext("/download", ObjectStorageUploadsTest::sendContent);

        IOException failure = assertThrows(IOException.class,
                () -> uploads(DATA.length - 1).putFromUrl("key", url("/download")));

        assertTrue(failure.getMessage().contains("size limit"));
        assertNull(gateway.request);
    }

    @Test
    void zeroRedirectLimitDoesNotContactTarget() {
        AtomicBoolean targetReached = new AtomicBoolean();
        server.createContext("/start", exchange -> {
            try (exchange) {
                exchange.getResponseHeaders().set("Location", "/download");
                exchange.sendResponseHeaders(302, -1);
            }
        });
        server.createContext("/download", exchange -> {
            targetReached.set(true);
            sendContent(exchange);
        });
        var source = new XHttpContentSource(client, XHttpDownloadOptions.builder()
                .allowedSource(uri -> true)
                .maxRedirects(0)
                .build());

        IOException failure = assertThrows(IOException.class, () -> source.open(url("/start")));

        assertTrue(failure.getMessage().contains("redirect limit"));
        assertFalse(targetReached.get());
    }

    @Test
    void rejectsRedirectBeforeContactingDisallowedTarget() {
        AtomicBoolean targetReached = new AtomicBoolean();
        server.createContext("/start", exchange -> {
            try (exchange) {
                exchange.getResponseHeaders().set("Location", "/blocked");
                exchange.sendResponseHeaders(302, -1);
            }
        });
        server.createContext("/blocked", exchange -> {
            targetReached.set(true);
            sendContent(exchange);
        });
        var uploads = uploads(DATA.length, TIMEOUT, uri -> uri.equals(url("/start")));

        IOException failure = assertThrows(IOException.class, () -> uploads.putFromUrl("key", url("/start")));

        assertTrue(failure.getMessage().contains("not allowed"));
        assertFalse(targetReached.get());
        assertNull(gateway.request);
    }

    @Test
    void expiredSourceDoesNotReachGateway() {
        server.createContext("/expired", exchange -> {
            try (exchange) {
                exchange.sendResponseHeaders(403, -1);
            }
        });

        IOException failure = assertThrows(IOException.class,
                () -> uploads(DATA.length).putFromUrl("key", url("/expired")));

        assertTrue(failure.getMessage().contains("HTTP 403"));
        assertNull(gateway.request);
    }

    @Test
    void timesOutWhileResponseBodyIsStillOpen() {
        CountDownLatch finishResponse = new CountDownLatch(1);
        AtomicBoolean bodyStarted = new AtomicBoolean();
        server.createContext("/slow", exchange -> {
            try (exchange) {
                exchange.sendResponseHeaders(200, 0);
                exchange.getResponseBody().write(DATA[0]);
                exchange.getResponseBody().flush();
                bodyStarted.set(true);
                finishResponse.await(10, SECONDS);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        });
        var uploads = uploads(DATA.length, Duration.ofSeconds(2), uri -> uri.equals(url("/slow")));

        try {
            assertThrows(HttpTimeoutException.class, () -> uploads.putFromUrl("key", url("/slow")));
            assertTrue(bodyStarted.get());
            assertNull(gateway.request);
        } finally {
            finishResponse.countDown();
        }
    }

    @Test
    void preservesInterruptWhenHttpDownloadIsInterrupted() {
        CountDownLatch finishResponse = new CountDownLatch(1);
        server.createContext("/waiting", exchange -> {
            try (exchange) {
                finishResponse.await(10, SECONDS);
                exchange.sendResponseHeaders(200, -1);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        });
        var uploads = uploads(DATA.length, TIMEOUT, uri -> {
            Thread.currentThread().interrupt();
            return uri.equals(url("/waiting"));
        });

        try {
            var failure = assertThrows(InterruptedIOException.class,
                    () -> uploads.putFromUrl("key", url("/waiting")));
            assertInstanceOf(InterruptedException.class, failure.getCause());
            assertTrue(Thread.currentThread().isInterrupted());
            assertNull(gateway.request);
        } finally {
            Thread.interrupted();
            finishResponse.countDown();
        }
    }

    @Test
    void propagatesProviderFailureAndClosesBody() {
        server.createContext("/download", ObjectStorageUploadsTest::sendContent);
        gateway.failure = new ObjectStorageProviderException("Unavailable", "storage failed", null);

        assertSame(gateway.failure, assertThrows(ObjectStorageProviderException.class,
                () -> uploads(DATA.length).putFromUrl("key", url("/download"))));
        assertThrows(IOException.class, gateway.request.getBody()::read);
    }

    private void assertUpload(String key) {
        assertEquals(key, gateway.request.getKey());
        assertEquals(DATA.length, gateway.request.getContentLength());
        assertArrayEquals(DATA, gateway.body);
    }

    private ObjectStorageUploads uploads(long maxBytes) {
        return uploads(maxBytes, TIMEOUT, uri -> "127.0.0.1".equals(uri.getHost())
                && uri.getPort() == server.getAddress().getPort());
    }

    private ObjectStorageUploads uploads(long maxBytes, Duration timeout, Predicate<URI> allowedSource) {
        return new ObjectStorageUploads(gateway, new XFileContentSource(),
                new XHttpContentSource(client, XHttpDownloadOptions.builder()
                        .maxDownloadBytes(maxBytes)
                        .downloadTimeout(timeout)
                        .allowedSource(allowedSource)
                        .build()));
    }

    private URI url(String path) {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path);
    }

    private static void sendContent(HttpExchange exchange) throws IOException {
        try (exchange) {
            exchange.getResponseHeaders().set("Content-Type", "application/x-test");
            exchange.sendResponseHeaders(200, 0);
            exchange.getResponseBody().write(DATA);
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
