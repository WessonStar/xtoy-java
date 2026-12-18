package dev.xtoy.common.io.content;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XHttpContentSourceTest {
    @Test
    void opensChunkedResponseUsingDefaultOptions() throws IOException {
        byte[] expected = {0, 1, (byte) 255};
        HttpServer server = newLoopbackServer();
        try (HttpClient client = newClient()) {
            server.createContext("/file", exchange -> {
                try (exchange) {
                    exchange.getResponseHeaders().set("Content-Type", "application/x-test");
                    exchange.sendResponseHeaders(200, 0);
                    exchange.getResponseBody().write(expected);
                }
            });
            server.start();
            var source = new XHttpContentSource(client, XHttpDownloadOptions.builder().build());

            XOpenedContent content = source.open(fileUrl(server));
            try (content) {
                assertEquals(expected.length, content.contentLength());
                assertEquals("application/x-test", content.contentType());
                assertArrayEquals(expected, content.body().readAllBytes());
            }
            assertThrows(IOException.class, content.body()::read);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void rejectsDisallowedSourceBeforeMakingRequest() throws IOException {
        AtomicBoolean requested = new AtomicBoolean();
        HttpServer server = newLoopbackServer();
        try (HttpClient client = newClient()) {
            server.createContext("/file", exchange -> {
                try (exchange) {
                    requested.set(true);
                    exchange.sendResponseHeaders(200, -1);
                }
            });
            server.start();
            var options = XHttpDownloadOptions.builder().allowedSource(uri -> false).build();
            var source = new XHttpContentSource(client, options);

            IOException failure = assertThrows(IOException.class, () -> source.open(fileUrl(server)));

            assertTrue(failure.getMessage().contains("not allowed"));
            assertFalse(requested.get());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void rejectsClientThatFollowsRedirectsAutomatically() {
        try (HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build()) {
            var options = XHttpDownloadOptions.builder().build();

            assertThrows(IllegalArgumentException.class, () -> new XHttpContentSource(client, options));
        }
    }

    private static HttpServer newLoopbackServer() throws IOException {
        return HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    }

    private static URI fileUrl(HttpServer server) {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/file");
    }

    private static HttpClient newClient() {
        return HttpClient.newBuilder().proxy(HttpClient.Builder.NO_PROXY)
                .connectTimeout(Duration.ofSeconds(5)).build();
    }
}
