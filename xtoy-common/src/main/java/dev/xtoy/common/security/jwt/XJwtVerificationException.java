package dev.xtoy.common.security.jwt;

/**
 * 令牌校验失败。{@link #reason()} 用于区分过期（可刷新）与非法（需重新登录）等场景。
 */
public class XJwtVerificationException extends XJwtException {

    /**
     * 校验失败原因。
     */
    public enum Reason {
        /** 令牌格式非法、无法解析 */
        MALFORMED,
        /** 令牌声明的算法不受支持或不在白名单内 */
        UNSUPPORTED_ALGORITHM,
        /** 找不到匹配的校验密钥 */
        KEY_NOT_FOUND,
        /** 签名校验失败 */
        INVALID_SIGNATURE,
        /** 缺少必需的声明（如 {@code exp}、{@code sub}） */
        MISSING_CLAIM,
        /** 令牌已过期 */
        EXPIRED,
        /** 令牌尚未生效 */
        NOT_YET_VALID,
        /** 签发方不匹配 */
        ISSUER_MISMATCH,
        /** 受众不匹配 */
        AUDIENCE_MISMATCH
    }

    private final Reason reason;

    public XJwtVerificationException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public XJwtVerificationException(Reason reason, String message, Throwable cause) {
        super(message, cause);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
