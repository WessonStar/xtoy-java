package dev.xtoy.common.security.jwt;

/**
 * JWT 处理的基础异常。
 */
public class JwtException extends RuntimeException {

    public JwtException(String message) {
        super(message);
    }

    public JwtException(String message, Throwable cause) {
        super(message, cause);
    }
}
