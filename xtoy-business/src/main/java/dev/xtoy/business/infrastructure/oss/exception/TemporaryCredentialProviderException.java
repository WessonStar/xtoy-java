package dev.xtoy.business.infrastructure.oss.exception;

import dev.xtoy.business.infrastructure.base.exception.ProviderException;

/**
 * 向云供应商申请对象存储临时凭证失败。
 */
public class TemporaryCredentialProviderException extends ProviderException {
    public TemporaryCredentialProviderException(String providerErrorCode, String message, Throwable cause) {
        super(providerErrorCode, message, cause);
    }
}
