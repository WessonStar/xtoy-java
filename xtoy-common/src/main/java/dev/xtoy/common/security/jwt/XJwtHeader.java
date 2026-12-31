package dev.xtoy.common.security.jwt;

import java.util.Objects;

/**
 * JOSE 头部中与签名选择相关的字段。
 *
 * @param algorithm 签名算法，必填
 * @param keyId 密钥标识（{@code kid}），传 {@code null} 表示使用默认密钥
 * @param type 令牌类型（{@code typ}），传 {@code null} 时默认为 {@code JWT}
 */
public record XJwtHeader(XJwtAlgorithm algorithm, String keyId, String type) {

    public XJwtHeader(XJwtAlgorithm algorithm, String keyId) {
        this(algorithm, keyId, null);
    }

    public XJwtHeader {
        Objects.requireNonNull(algorithm, "algorithm");
        type = type == null ? "JWT" : type;
    }
}
