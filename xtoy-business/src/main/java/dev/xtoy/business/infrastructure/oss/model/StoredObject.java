package dev.xtoy.business.infrastructure.oss.model;

import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

/**
 * 已打开的对象内容流及其元数据，适合在 try-with-resources 中使用。
 *
 * @param metadata GetObject 响应中的对象元数据
 * @param body GetObject 的响应体，关闭此对象时一并关闭
 */
public record StoredObject(ObjectMetadata metadata, InputStream body) implements AutoCloseable {
    public StoredObject {
        Objects.requireNonNull(metadata, "metadata");
        Objects.requireNonNull(body, "body");
    }

    @Override
    public void close() throws IOException {
        body.close();
    }
}
