package dev.xtoy.common.security.jwt;

import java.time.Duration;
import java.util.Set;
import lombok.Builder;

/**
 * JWT 校验策略。
 *
 * @param expectedIssuer 期望的 {@code iss}，传 {@code null} 表示不校验
 * @param expectedAudience 期望出现在 {@code aud} 中的受众，传 {@code null} 表示不校验
 * @param allowedAlgorithms 允许的算法白名单，必填且非空；校验时不会采信令牌头部自行声明的算法
 * @param clockSkew 时间校验的容忍偏移，默认 60 秒
 */
public record XJwtVerificationPolicy(String expectedIssuer, String expectedAudience,
                                    Set<XJwtAlgorithm> allowedAlgorithms, Duration clockSkew) {

    @Builder
    public XJwtVerificationPolicy {
        allowedAlgorithms = allowedAlgorithms == null ? Set.of() : Set.copyOf(allowedAlgorithms);
        if (allowedAlgorithms.isEmpty()) {
            throw new IllegalArgumentException("allowedAlgorithms must not be empty");
        }
        clockSkew = clockSkew == null ? Duration.ofSeconds(60) : clockSkew;
        if (clockSkew.isNegative()) {
            throw new IllegalArgumentException("clockSkew must not be negative");
        }
    }
}
