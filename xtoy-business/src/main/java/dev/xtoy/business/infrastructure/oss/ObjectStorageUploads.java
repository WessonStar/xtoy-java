package dev.xtoy.business.infrastructure.oss;

import dev.xtoy.common.io.content.XContentSource;
import dev.xtoy.common.io.content.XOpenedContent;
import dev.xtoy.business.infrastructure.oss.model.PutObjectRequest;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;

/**
 * 将来源组件打开的内容上传到网关绑定的存储桶。
 */
public final class ObjectStorageUploads {
    private final ObjectStorageGateway gateway;
    private final XContentSource<Path> fileSource;
    private final XContentSource<URI> httpSource;

    public ObjectStorageUploads(ObjectStorageGateway gateway, XContentSource<Path> fileSource,
                                XContentSource<URI> httpSource) {
        this.gateway = Objects.requireNonNull(gateway, "gateway");
        this.fileSource = Objects.requireNonNull(fileSource, "fileSource");
        this.httpSource = Objects.requireNonNull(httpSource, "httpSource");
    }

    public void putFile(String key, Path path) throws IOException {
        put(key, fileSource, path);
    }

    public void putFromUrl(String key, URI sourceUrl) throws IOException {
        put(key, httpSource, sourceUrl);
    }

    /**
     * 从指定来源读取内容并上传到目标对象键。
     */
    public <L> void put(String key, XContentSource<L> source, L location) throws IOException {
        requireKey(key);
        upload(key, source.open(location));
    }

    private void upload(String key, XOpenedContent content) throws IOException {
        try (content) {
            gateway.putObject(PutObjectRequest.builder()
                    .key(key)
                    .body(content.body())
                    .contentLength(content.contentLength())
                    .contentType(content.contentType())
                    .metadata(Map.of())
                    .build());
        }
    }

    private static void requireKey(String key) {
        if (key == null || key.isEmpty()) {
            throw new IllegalArgumentException("key must not be empty");
        }
    }
}
