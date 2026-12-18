package infrastructure.oss.exception;

import infrastructure.base.exception.ProviderException;

/**
 * 调用对象存储供应商失败。
 */
public class ObjectStorageProviderException extends ProviderException {
    public ObjectStorageProviderException(String providerErrorCode, String message, Throwable cause) {
        super(providerErrorCode, message, cause);
    }
}
