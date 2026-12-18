package dev.xtoy.business.infrastructure.oss.model;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

/**
 * 对象存储临时凭证请求。
 *
 * @param bucket 授权访问的存储桶名称，对应 S3 的 Bucket
 * @param grants 要授予的对象访问权限，由适配器转换为供应商的会话策略
 * @param validity 请求有效期，必须为正数。AWS STS 适配器需按 DurationSeconds 提交
 */
public record ObjectStorageCredentialRequest(String bucket, List<ObjectStorageGrant> grants, Duration validity) {
    public ObjectStorageCredentialRequest {
        if (bucket == null || bucket.isBlank()) {
            throw new IllegalArgumentException("bucket must not be blank");
        }
        grants = List.copyOf(grants);
        if (grants.isEmpty()) {
            throw new IllegalArgumentException("grants must not be empty");
        }
        Objects.requireNonNull(validity, "validity");
        if (validity.isZero() || validity.isNegative()) {
            throw new IllegalArgumentException("validity must be positive");
        }
    }
}
