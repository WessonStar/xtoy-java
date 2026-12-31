package dev.xtoy.common.security.jwt;

/**
 * 支持的 JWS 签名算法。名称与 RFC 7518 注册的 {@code alg} 值一致。
 */
public enum XJwtAlgorithm {
    HS256(true), HS384(true), HS512(true),
    RS256(false), RS384(false), RS512(false),
    PS256(false), PS384(false), PS512(false),
    ES256(false), ES384(false), ES512(false),
    EdDSA(false);

    private final boolean hmac;

    XJwtAlgorithm(boolean hmac) {
        this.hmac = hmac;
    }

    /**
     * @return 是否对称算法（HMAC，签发与校验共用同一个密钥）
     */
    public boolean isHmac() {
        return hmac;
    }
}
