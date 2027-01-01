package dev.xtoy.common.identifier;

import java.io.Serial;

/**
 * ID 生成异常。
 */
public class XIdGeneratorException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public XIdGeneratorException(String message) {
        super(message);
    }

    public XIdGeneratorException(String message, Throwable cause) {
        super(message, cause);
    }
}
