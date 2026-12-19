package dev.xtoy.business.infrastructure.email.exception;

import dev.xtoy.business.infrastructure.base.exception.ProviderException;

import java.io.Serial;

/**
 * 调用邮件服务失败。
 */
public class EmailProviderException extends ProviderException {
    @Serial
    private static final long serialVersionUID = 1L;

    public EmailProviderException(String providerErrorCode, String message, Throwable cause) {
        super(providerErrorCode, message, cause);
    }
}
