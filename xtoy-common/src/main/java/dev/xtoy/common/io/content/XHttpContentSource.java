package dev.xtoy.common.io.content;

import java.io.Closeable;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Flow;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * 从 HTTP 下载内容，提供可读取且长度已知的流。
 */
public final class XHttpContentSource implements XContentSource<URI> {
    private final HttpClient httpClient;
    private final XHttpDownloadOptions options;
    private final long downloadTimeoutNanos;

    /**
     * @param httpClient HTTP 客户端，重定向策略必须为 {@link HttpClient.Redirect#NEVER}
     * @param options 下载大小、总时限、重定向次数和允许的来源
     */
    public XHttpContentSource(HttpClient httpClient, XHttpDownloadOptions options) {
        this.httpClient = Objects.requireNonNull(httpClient, "httpClient");
        if (httpClient.followRedirects() != HttpClient.Redirect.NEVER) {
            throw new IllegalArgumentException("httpClient must not follow redirects automatically");
        }
        this.options = Objects.requireNonNull(options, "options");
        this.downloadTimeoutNanos = options.getDownloadTimeout().toNanos();
    }

    /**
     * 下载后打开内容流。调用方关闭返回值时会一并删除临时文件。
     *
     * @throws IOException 来源不被允许、下载失败或临时文件操作失败
     * @throws InterruptedIOException 下载被中断，同时恢复线程中断标记
     */
    @Override
    public XOpenedContent open(URI sourceUrl) throws IOException {
        Path stagedFile = Files.createTempFile("http-content-", ".tmp");
        try {
            try {
                String contentType = download(sourceUrl, stagedFile);
                return XFileContentSource.openFile(stagedFile, contentType,
                        () -> Files.deleteIfExists(stagedFile));
            } catch (IOException | InterruptedException | RuntimeException | Error failure) {
                try (Closeable cleanup = () -> Files.deleteIfExists(stagedFile)) {
                    throw failure;
                }
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            InterruptedIOException failure = new InterruptedIOException("Source download interrupted");
            failure.initCause(interrupted);
            throw failure;
        }
    }

    private String download(URI sourceUrl, Path stagedFile) throws IOException, InterruptedException {
        long startedAt = System.nanoTime();
        URI currentUrl = sourceUrl;
        try (FileChannel output = FileChannel.open(stagedFile, StandardOpenOption.WRITE)) {
            for (int redirects = 0; ; redirects++) {
                checkSource(currentUrl);
                HttpRequest request = HttpRequest.newBuilder(currentUrl)
                        .header("Accept-Encoding", "identity")
                        .GET()
                        .build();
                HttpResponse<Void> response = downloadResponse(request, output, startedAt);
                switch (response.statusCode()) {
                    case 200 -> {
                        return response.headers().firstValue("Content-Type").orElse(null);
                    }
                    case 301, 302, 303, 307, 308 -> {
                        if (redirects == options.getMaxRedirects()) {
                            throw new IOException("Source download exceeded the redirect limit");
                        }
                        currentUrl = redirectTarget(currentUrl, response);
                    }
                    default -> throw new IOException("Source download returned HTTP " + response.statusCode());
                }
            }
        }
    }

    private HttpResponse<Void> downloadResponse(HttpRequest request, FileChannel output, long startedAt)
            throws IOException, InterruptedException {
        remainingNanos(startedAt);
        CompletableFuture<HttpResponse<Void>> response = httpClient.sendAsync(request, info ->
                new DownloadBody(info.statusCode() == 200 ? output : null, options.getMaxDownloadBytes()));
        try {
            return response.get(remainingNanos(startedAt), TimeUnit.NANOSECONDS);
        } catch (TimeoutException exception) {
            throw new HttpTimeoutException("Source download timed out");
        } catch (ExecutionException exception) {
            if (exception.getCause() instanceof IOException ioException) {
                throw ioException;
            }
            throw new IOException("Source download failed", exception.getCause());
        } finally {
            if (!response.isDone()) {
                response.cancel(true);
            }
        }
    }

    private long remainingNanos(long startedAt) throws HttpTimeoutException {
        long remaining = downloadTimeoutNanos - (System.nanoTime() - startedAt);
        if (remaining <= 0) {
            throw new HttpTimeoutException("Source download timed out");
        }
        return remaining;
    }

    private void checkSource(URI url) throws IOException {
        if (url == null || url.getHost() == null || url.getUserInfo() != null
                || url.getFragment() != null
                || !("https".equalsIgnoreCase(url.getScheme()) || "http".equalsIgnoreCase(url.getScheme()))
                || !options.getAllowedSource().test(url)) {
            throw new IOException("Source URL is not allowed");
        }
    }

    private static URI redirectTarget(URI url, HttpResponse<?> response) throws IOException {
        String location = response.headers().firstValue("Location")
                .orElseThrow(() -> new IOException("Source redirect has no Location header"));
        try {
            if (location.startsWith("?")) {
                String address = url.toString();
                int queryStart = address.indexOf('?');
                return URI.create((queryStart < 0 ? address : address.substring(0, queryStart)) + location);
            }
            return url.resolve(location);
        } catch (IllegalArgumentException exception) {
            throw new IOException("Source redirect has an invalid Location header");
        }
    }

    private static final class DownloadBody implements HttpResponse.BodySubscriber<Void> {
        private final FileChannel output;
        private final CompletableFuture<Void> body = new CompletableFuture<>();
        private long remaining;
        private Flow.Subscription subscription;

        private DownloadBody(FileChannel output, long maxBytes) {
            this.output = output;
            this.remaining = maxBytes;
        }

        @Override
        public CompletionStage<Void> getBody() {
            return body;
        }

        @Override
        public void onSubscribe(Flow.Subscription subscription) {
            this.subscription = subscription;
            subscription.request(1);
        }

        @Override
        public void onNext(List<ByteBuffer> buffers) {
            try {
                for (ByteBuffer buffer : buffers) {
                    remaining -= buffer.remaining();
                    if (remaining < 0) {
                        throw new IOException("Source download exceeded the size limit");
                    }
                    if (output != null) {
                        while (buffer.hasRemaining()) {
                            output.write(buffer);
                        }
                    }
                }
                subscription.request(1);
            } catch (IOException exception) {
                subscription.cancel();
                onError(exception);
            }
        }

        @Override
        public void onError(Throwable error) {
            body.completeExceptionally(error);
        }

        @Override
        public void onComplete() {
            body.complete(null);
        }
    }
}
