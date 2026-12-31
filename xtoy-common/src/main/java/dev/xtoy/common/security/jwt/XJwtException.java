package dev.xtoy.common.security.jwt;

/**
 * JWT 处理的基础异常。
 */
public class XJwtException extends RuntimeException {

    public XJwtException(String message) {
        super(message);
    }

    public XJwtException(String message, Throwable cause) {
        super(message, cause);
    }
}
