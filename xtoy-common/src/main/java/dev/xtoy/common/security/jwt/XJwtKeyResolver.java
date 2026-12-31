package dev.xtoy.common.security.jwt;

import java.util.List;

/**
 * 密钥定位 SPI：把「算法 + kid」映射到具体密钥。
 * 单密钥、多密钥轮换、远程 JWKS 均通过该接口扩展。
 */
public interface XJwtKeyResolver {

    /**
     * 查找签发密钥。
     *
     * @param algorithm 签名算法
     * @param keyId 头部中的 {@code kid}，为 {@code null} 时使用默认密钥
     * @return 匹配的密钥，不存在时返回 {@code null}
     */
    XJwtKey signingKey(XJwtAlgorithm algorithm, String keyId);

    /**
     * 查找校验密钥候选列表，实现可按 {@code kid} 精确匹配或返回多把候选用于轮换。
     *
     * @param algorithm 签名算法
     * @param keyId 头部中的 {@code kid}，为 {@code null} 时使用默认密钥
     * @return 候选密钥，不存在时返回空列表
     */
    List<XJwtKey> verificationKeys(XJwtAlgorithm algorithm, String keyId);
}
