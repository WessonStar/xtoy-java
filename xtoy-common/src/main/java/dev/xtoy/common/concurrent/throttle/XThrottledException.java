package dev.xtoy.common.concurrent.throttle;

import java.io.Serial;
import java.time.Duration;
import java.util.Optional;

/**
 * 操作因限流或冷却期被拒绝，可携带建议的重试等待时间。
 */
public class XThrottledException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    private final Duration retryAfter;

    public XThrottledException(String message) {
        this(message, null, null);
    }

    public XThrottledException(String message, Duration retryAfter) {
        this(message, retryAfter, null);
    }

    /**
     * @param message 拒绝原因
     * @param retryAfter 建议至少等待的时长，必须为非负数，未知时传 {@code null}
     * @param cause 原始异常，允许为 {@code null}
     * @throws IllegalArgumentException 建议等待时长为负数
     */
    public XThrottledException(String message, Duration retryAfter, Throwable cause) {
        super(message, cause);
        if (retryAfter != null && retryAfter.isNegative()) {
            throw new IllegalArgumentException("retryAfter must not be negative");
        }
        this.retryAfter = retryAfter;
    }

    /**
     * 返回建议等待时长。等待时长未知时返回 {@link Optional#empty()}。
     */
    public Optional<Duration> getRetryAfter() {
        return Optional.ofNullable(retryAfter);
    }
}
