package dev.xtoy.common.io.content;

import lombok.Builder;
import lombok.Getter;

import java.net.URI;
import java.time.Duration;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * HTTP 下载选项。通过 builder 覆盖所需选项。
 */
@Getter
@Builder
public final class XHttpDownloadOptions {
    /** 下载大小上限，单位为字节，默认 32 MiB。 */
    @Builder.Default
    private final long maxDownloadBytes = 32L * 1024 * 1024;

    /** 从首次请求到响应体下载完成的总时限，默认 30 秒。 */
    @Builder.Default
    private final Duration downloadTimeout = Duration.ofSeconds(30);

    /** 最多跟随的重定向次数，默认为 5，设为 0 时禁用重定向。 */
    @Builder.Default
    private final int maxRedirects = 5;

    /** 初始 URL 和每次重定向都必须满足的条件，默认允许所有来源。 */
    @Builder.Default
    private final Predicate<URI> allowedSource = uri -> true;

    private XHttpDownloadOptions(long maxDownloadBytes, Duration downloadTimeout, int maxRedirects,
                                 Predicate<URI> allowedSource) {
        Objects.requireNonNull(downloadTimeout, "downloadTimeout");
        if (maxDownloadBytes <= 0 || downloadTimeout.isZero() || downloadTimeout.isNegative()) {
            throw new IllegalArgumentException("download limits must be positive");
        }
        if (maxRedirects < 0) {
            throw new IllegalArgumentException("maxRedirects must not be negative");
        }
        this.maxDownloadBytes = maxDownloadBytes;
        this.downloadTimeout = downloadTimeout;
        this.maxRedirects = maxRedirects;
        this.allowedSource = Objects.requireNonNull(allowedSource, "allowedSource");
    }
}
