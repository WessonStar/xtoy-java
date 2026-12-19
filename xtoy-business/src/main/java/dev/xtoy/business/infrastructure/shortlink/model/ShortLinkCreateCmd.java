package dev.xtoy.business.infrastructure.shortlink.model;

import lombok.Builder;

import java.net.URI;
import java.time.Duration;
import java.util.Objects;

/**
 * 短链创建命令。
 *
 * @param targetUrl 目标地址，必须为带主机名的绝对 HTTP 或 HTTPS URI
 * @param alias 自定义短链标识，必须非空白并符合供应商的格式要求。传 {@code null} 时由供应商生成
 * @param validity 自创建起算的有效期，必须为正数。传 {@code null} 时使用供应商默认设置
 */
public record ShortLinkCreateCmd(URI targetUrl, String alias, Duration validity) {
    @Builder
    public ShortLinkCreateCmd {
        Objects.requireNonNull(targetUrl, "targetUrl");
        if (targetUrl.getHost() == null
                || !("http".equalsIgnoreCase(targetUrl.getScheme()) || "https".equalsIgnoreCase(targetUrl.getScheme()))) {
            throw new IllegalArgumentException("targetUrl must be an absolute HTTP or HTTPS URI with a host");
        }
        if (alias != null && alias.isBlank()) {
            throw new IllegalArgumentException("alias must not be blank");
        }
        if (validity != null && (validity.isZero() || validity.isNegative())) {
            throw new IllegalArgumentException("validity must be positive");
        }
    }
}
