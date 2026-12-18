package demo.infrastructure.location.exception;

import java.io.Serial;

/**
 * 调用 IP 定位供应商失败。
 */
public class IpLocationProviderException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    private final String providerErrorCode;

    /**
     * @param providerErrorCode 用于排查的供应商错误码，供应商未返回错误码时传 {@code null}
     * @param message 故障描述
     * @param cause 原始异常，没有原始异常时传 {@code null}
     */
    public IpLocationProviderException(String providerErrorCode, String message, Throwable cause) {
        super(message, cause);
        this.providerErrorCode = providerErrorCode;
    }

    public String getProviderErrorCode() {
        return providerErrorCode;
    }
}
