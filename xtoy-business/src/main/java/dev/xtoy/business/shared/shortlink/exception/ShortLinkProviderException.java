package dev.xtoy.business.shared.shortlink.exception;

import dev.xtoy.business.shared.base.exception.ProviderException;

import java.io.Serial;

/**
 * 调用短链供应商服务失败。
 */
public class ShortLinkProviderException extends ProviderException {
    @Serial
    private static final long serialVersionUID = 1L;

    public ShortLinkProviderException(String providerErrorCode, String message, Throwable cause) {
        super(providerErrorCode, message, cause);
    }
}
