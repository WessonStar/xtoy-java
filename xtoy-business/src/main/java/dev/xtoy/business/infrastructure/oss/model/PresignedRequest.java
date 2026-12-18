package dev.xtoy.business.infrastructure.oss.model;

import java.net.URI;
import java.util.Map;
import java.util.Objects;

/**
 * 预签名请求的地址及请求头。HTTP 方法由生成该请求的网关方法决定。
 *
 * @param url 预签名 URL，调用方应原样使用，包括签名查询参数
 * @param headers 调用方必须显式设置的请求头，无必需头时为空映射
 */
public record PresignedRequest(URI url, Map<String, String> headers) {
    public PresignedRequest {
        Objects.requireNonNull(url, "url");
        headers = Map.copyOf(headers);
    }
}
