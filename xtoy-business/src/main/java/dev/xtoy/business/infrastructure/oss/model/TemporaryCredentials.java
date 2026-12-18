package dev.xtoy.business.infrastructure.oss.model;

import lombok.Getter;

import java.time.Instant;
import java.util.Objects;

/**
 * 云供应商签发的临时访问凭证及其实际过期时间。
 */
@Getter
public final class TemporaryCredentials {
    /** 临时访问密钥 ID，对应 AWS STS 的 AccessKeyId，用于标识签名所用的密钥。 */
    private final String accessKeyId;

    /** 临时访问密钥，对应 SecretAccessKey，用于计算请求签名。 */
    private final String secretAccessKey;

    /** STS 会话令牌，对应 SessionToken，由客户端在使用临时凭证时随请求提交。 */
    private final String sessionToken;

    /** 供应商返回的实际过期时间，对应 Expiration。 */
    private final Instant expiration;

    public TemporaryCredentials(String accessKeyId, String secretAccessKey, String sessionToken, Instant expiration) {
        this.accessKeyId = requireCredential(accessKeyId, "accessKeyId");
        this.secretAccessKey = requireCredential(secretAccessKey, "secretAccessKey");
        this.sessionToken = requireCredential(sessionToken, "sessionToken");
        this.expiration = Objects.requireNonNull(expiration, "expiration");
    }

    private static String requireCredential(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value;
    }

    @Override
    public String toString() {
        return "TemporaryCredentials(expiration=" + expiration + ")";
    }
}
