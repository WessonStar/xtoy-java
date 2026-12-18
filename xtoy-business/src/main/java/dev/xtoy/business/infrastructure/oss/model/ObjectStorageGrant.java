package dev.xtoy.business.infrastructure.oss.model;

import java.util.Objects;
import java.util.Set;

/**
 * 对单个对象键或一个对象键前缀授予的操作权限。
 *
 * @param scope 对象匹配方式
 * @param keyOrPrefix 对象键或前缀，按字面值匹配，不解释为供应商通配模式
 * @param operations 在此范围内允许的操作
 */
public record ObjectStorageGrant(Scope scope, String keyOrPrefix, Set<Operation> operations) {
    public ObjectStorageGrant {
        Objects.requireNonNull(scope, "scope");
        if (keyOrPrefix == null || keyOrPrefix.isEmpty()) {
            throw new IllegalArgumentException("keyOrPrefix must not be empty");
        }
        operations = Set.copyOf(operations);
        if (operations.isEmpty()) {
            throw new IllegalArgumentException("operations must not be empty");
        }
    }

    public enum Scope {
        /** 匹配单个完整的 S3 对象键。 */
        EXACT_KEY,

        /** 匹配所有以指定字符串开头的对象键。 */
        PREFIX
    }

    public enum Operation {
        /** 读取对象，对应 IAM 操作 s3:GetObject。 */
        GET_OBJECT,

        /** 写入对象，对应 IAM 操作 s3:PutObject。 */
        PUT_OBJECT
    }
}
