package demo.infrastructure.auth.exception;

import lombok.Getter;

import java.io.Serial;

/**
 * 调用一键登录供应商失败。
 */
@Getter
public class OneClickLoginProviderException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用于排查的供应商错误码，没有错误码时返回 {@code null}
     */
    private final String providerErrorCode;

    /**
     * @param providerErrorCode 用于排查的供应商错误码，供应商未返回错误码时传 {@code null}
     * @param message 故障描述
     * @param cause 原始异常，没有原始异常时传 {@code null}
     */
    public OneClickLoginProviderException(String providerErrorCode, String message, Throwable cause) {
        super(message, cause);
        this.providerErrorCode = providerErrorCode;
    }

}
