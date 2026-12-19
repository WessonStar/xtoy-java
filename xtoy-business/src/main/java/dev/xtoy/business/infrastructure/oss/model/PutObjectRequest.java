package dev.xtoy.business.infrastructure.oss.model;

import com.google.common.net.MediaType;
import lombok.Builder;
import lombok.Getter;

import java.io.InputStream;
import java.util.Map;
import java.util.Objects;

/**
 * 上传对象所需的参数。内容流由调用方关闭。
 */
@Getter
@Builder
public final class PutObjectRequest {
    /** 目标对象键，对应 S3 的 Key，按原样使用。 */
    private final String key;

    /** 上传请求体，由调用方关闭。 */
    private final InputStream body;

    /** 请求体大小，单位为字节，对应 Content-Length。 */
    private final long contentLength;

    /** 请求体的 MIME 类型，对应 Content-Type。 */
    private final String contentType;

    /** S3 PutObject 的 Metadata。键仅包含元数据名称，适配器负责添加 x-amz-meta- 前缀。 */
    private final Map<String, String> metadata;

    /**
     * @param key 目标对象键，必须非空
     * @param body 上传请求体
     * @param contentLength 从流中上传的字节数，允许为零
     * @param contentType MIME 类型，传 {@code null} 时使用 {@code application/octet-stream}
     * @param metadata 自定义元数据，无自定义元数据时传空映射
     */
    public PutObjectRequest(String key, InputStream body, long contentLength,
                            String contentType, Map<String, String> metadata) {
        if (key == null || key.isEmpty()) {
            throw new IllegalArgumentException("key must not be empty");
        }
        if (contentLength < 0) {
            throw new IllegalArgumentException("contentLength must not be negative");
        }
        this.key = key;
        this.body = Objects.requireNonNull(body, "body");
        this.contentLength = contentLength;
        this.contentType = contentType == null ? MediaType.OCTET_STREAM.toString() : contentType;
        this.metadata = Map.copyOf(metadata);
    }
}
