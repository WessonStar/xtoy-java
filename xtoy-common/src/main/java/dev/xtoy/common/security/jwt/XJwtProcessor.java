package dev.xtoy.common.security.jwt;

/**
 * JWT 处理门面：签发、校验、窥探头部。
 * 实现必须线程安全。
 */
public interface XJwtProcessor {

    /**
     * 使用默认算法与默认密钥签发令牌。
     *
     * @param claims 声明集合
     * @return 紧凑序列化的 JWS 字符串
     * @throws XJwtException 未配置默认算法或签发失败
     */
    String sign(XJwtClaims claims);

    /**
     * 按指定头部（算法 / kid / typ）签发令牌。
     *
     * @param header 头部信息
     * @param claims 声明集合
     * @return 紧凑序列化的 JWS 字符串
     * @throws XJwtException 找不到签发密钥或签发失败
     */
    String sign(XJwtHeader header, XJwtClaims claims);

    /**
     * 使用默认校验策略校验令牌。
     *
     * @param token 紧凑序列化的 JWS 字符串
     * @return 校验通过的声明集合
     * @throws XJwtVerificationException 校验失败
     * @throws XJwtException 未配置默认策略
     */
    XJwtClaims verify(String token);

    /**
     * 使用指定校验策略校验令牌。先验签，再校验时间与注册声明。
     *
     * @param token 紧凑序列化的 JWS 字符串
     * @param policy 校验策略
     * @return 校验通过的声明集合
     * @throws XJwtVerificationException 校验失败
     */
    XJwtClaims verify(String token, XJwtVerificationPolicy policy);

    /**
     * 仅解码头部，<b>不验签</b>。返回值不可信，只应用于按 {@code kid} 选密钥或路由。
     *
     * @param token 紧凑序列化的 JWS 字符串
     * @return 头部信息
     * @throws XJwtVerificationException 令牌无法解析或算法不受支持
     */
    XJwtHeader peekHeader(String token);
}
