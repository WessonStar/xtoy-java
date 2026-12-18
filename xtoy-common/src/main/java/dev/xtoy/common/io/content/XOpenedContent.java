package dev.xtoy.common.io.content;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

/**
 * 已打开的内容流及其字节长度、MIME 类型。调用方负责关闭此对象。
 */
public final class XOpenedContent implements Closeable {
    private final InputStream body;
    private final long contentLength;
    private final String contentType;
    private final Closeable cleanup;

    /**
     * @param body 内容流，关闭此对象时一并关闭
     * @param contentLength 内容长度，单位为字节
     * @param contentType MIME 类型，未知时传 {@code null}
     * @param cleanup 关闭内容流后要释放的额外资源，无额外资源时传 {@code null}
     */
    public XOpenedContent(InputStream body, long contentLength, String contentType, Closeable cleanup) {
        this.body = Objects.requireNonNull(body, "body");
        if (contentLength < 0) {
            throw new IllegalArgumentException("contentLength must not be negative");
        }
        this.contentLength = contentLength;
        this.contentType = contentType;
        this.cleanup = cleanup;
    }

    public InputStream body() {
        return body;
    }

    public long contentLength() {
        return contentLength;
    }

    /** 未知时返回 {@code null}。 */
    public String contentType() {
        return contentType;
    }

    @Override
    public void close() throws IOException {
        try (Closeable release = cleanup; InputStream stream = body) {
            // 先关闭内容流，再释放来源资源。
        }
    }
}
