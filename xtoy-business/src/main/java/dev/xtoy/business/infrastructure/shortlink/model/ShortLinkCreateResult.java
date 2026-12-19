package dev.xtoy.business.infrastructure.shortlink.model;

import java.net.URI;
import java.time.Instant;
import java.util.Objects;

/**
 * 短链创建成功的结果。
 *
 * @param shortUrl 供应商返回的带主机名的绝对 HTTP 或 HTTPS 短链地址
 * @param providerLinkId 供应商返回的短链记录标识，未提供时为 {@code null}
 * @param expiresAt 供应商返回的实际过期时间，未提供时为 {@code null}
 */
public record ShortLinkCreateResult(URI shortUrl, String providerLinkId, Instant expiresAt) {
    public ShortLinkCreateResult {
        Objects.requireNonNull(shortUrl, "shortUrl");
        if (shortUrl.getHost() == null
                || !("http".equalsIgnoreCase(shortUrl.getScheme()) || "https".equalsIgnoreCase(shortUrl.getScheme()))) {
            throw new IllegalArgumentException("shortUrl must be an absolute HTTP or HTTPS URI with a host");
        }
    }
}
