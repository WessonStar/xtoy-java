package dev.xtoy.common.security.jwt;

import java.security.Key;
import java.util.Objects;

/**
 * 绑定到具体算法和标识的密钥材料。
 *
 * @param keyId 密钥标识，可为 {@code null}
 * @param algorithm 该密钥适用的签名算法
 * @param material 密钥材料：HMAC 为 {@link javax.crypto.SecretKey}，签发为非对称私钥，校验为公钥
 */
public record XJwtKey(String keyId, XJwtAlgorithm algorithm, Key material) {

    public XJwtKey {
        Objects.requireNonNull(algorithm, "algorithm");
        Objects.requireNonNull(material, "material");
    }
}
