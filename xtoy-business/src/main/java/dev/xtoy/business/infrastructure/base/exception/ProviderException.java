package dev.xtoy.business.infrastructure.base.exception;

import lombok.Getter;

import java.io.Serial;

/**
 * 调用外部供应商服务失败。
 */
@Getter
public abstract class ProviderException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用于排查的供应商错误码，未提供时返回 {@code null}
     */
    private final String providerErrorCode;

    /**
     * @param providerErrorCode 供应商错误码，未提供时传 {@code null}
     * @param message 故障描述
     * @param cause 原始异常，未提供时传 {@code null}
     */
    protected ProviderException(String providerErrorCode, String message, Throwable cause) {
        super(message, cause);
        this.providerErrorCode = providerErrorCode;
    }

}
