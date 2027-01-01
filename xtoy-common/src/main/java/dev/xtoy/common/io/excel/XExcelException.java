package dev.xtoy.common.io.excel;

import java.io.Serial;

/**
 * Excel 读写失败。消息中应尽量包含行号或列名以便定位。
 */
public class XExcelException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public XExcelException(String message) {
        super(message);
    }

    public XExcelException(String message, Throwable cause) {
        super(message, cause);
    }
}
