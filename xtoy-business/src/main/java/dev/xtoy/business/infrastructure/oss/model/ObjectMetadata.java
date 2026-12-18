package dev.xtoy.business.infrastructure.oss.model;

import lombok.Value;

import java.time.Instant;
import java.util.Map;

/**
 * 对象的元数据。自定义元数据为空时使用空映射。
 */
@Value
public class ObjectMetadata {
    /** 对象大小，单位为字节，对应 Content-Length。 */
    long contentLength;

    /** 对象的 MIME 类型，对应 Content-Type。 */
    String contentType;

    /** 对象最后修改时间，对应 Last-Modified。 */
    Instant lastModified;

    /** 供应商返回的 ETag，可为空。应视为不透明的实体标签。 */
    String eTag;

    /** S3 GetObject 或 HeadObject 的 Metadata，键为去掉 x-amz-meta- 前缀后的名称。 */
    Map<String, String> metadata;

    public ObjectMetadata(long contentLength, String contentType, Instant lastModified,
                          String eTag, Map<String, String> metadata) {
        this.contentLength = contentLength;
        this.contentType = contentType;
        this.lastModified = lastModified;
        this.eTag = eTag;
        this.metadata = Map.copyOf(metadata);
    }
}
