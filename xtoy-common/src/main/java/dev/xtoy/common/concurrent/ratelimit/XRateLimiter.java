package dev.xtoy.common.concurrent.ratelimit;

/**
 * 按键限流。限流规则由实例配置，每次调用使用指定键的配额。
 *
 * @param <K> 限流键类型
 */
@FunctionalInterface
public interface XRateLimiter<K> {
    /**
     * 尝试获取指定数量的许可。配额不足时直接返回拒绝结果。
     * 配额检查和扣减应在实现的作用范围内原子完成。允许时扣减全部请求许可，拒绝时不扣减。
     *
     * @param key 限流键，不能为空
     * @param permits 请求的许可数量，必须为正数
     * @return 限流判定结果
     * @throws NullPointerException 限流键为空
     * @throws IllegalArgumentException 许可数量为零或负数
     * @throws RuntimeException 无法完成判定，例如存储访问失败
     */
    XRateLimitDecision tryAcquire(K key, int permits);

    /**
     * 尝试获取一个许可。
     *
     * @param key 限流键，不能为空
     * @return 限流判定结果
     */
    default XRateLimitDecision tryAcquire(K key) {
        return tryAcquire(key, 1);
    }
}
