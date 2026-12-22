package dev.xtoy.common.concurrent.ratelimit;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

/**
 * 限流判定结果。
 *
 * @param allowed 是否已获取全部请求许可
 * @param retryAfter 被拒绝后建议至少等待的时长，必须为正数。已允许或无法估算时为空
 */
public record XRateLimitDecision(boolean allowed, Optional<Duration> retryAfter) {
    public XRateLimitDecision {
        Objects.requireNonNull(retryAfter, "retryAfter");
        if (retryAfter.isPresent() && (allowed || !retryAfter.get().isPositive())) {
            throw new IllegalArgumentException("retryAfter must be positive and can only be set when denied");
        }
    }
}
