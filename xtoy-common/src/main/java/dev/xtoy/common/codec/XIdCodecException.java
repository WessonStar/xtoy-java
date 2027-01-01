package dev.xtoy.common.codec;

import java.io.Serial;

/**
 * ID 短码编解码异常。
 */
public class XIdCodecException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public XIdCodecException(String message) {
        super(message);
    }

    public XIdCodecException(String message, Throwable cause) {
        super(message, cause);
    }
}
