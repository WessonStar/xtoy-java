package dev.xtoy.common.concurrent.throttle;

import java.time.Duration;

/**
 * 按键管理冷却期。每个键对应独立的冷却范围，例如一个供应商账号或发送通道。
 *
 * @param <K> 冷却键类型
 */
public interface XCooldown<K> {
    /**
     * 返回指定键的剩余冷却时间。该键当前不在冷却期时返回 {@link Duration#ZERO}。
     *
     * @param key 冷却键，不能为空
     * @throws NullPointerException 冷却键为空
     */
    Duration remaining(K key);

    /**
     * 从本次调用起开启或延长指定键的冷却期。同一个键并发调用时也必须保留最晚的截止时间。
     *
     * @param key 冷却键，不能为空
     * @param duration 冷却时长，必须为正数
     * @throws NullPointerException 冷却键或冷却时长为空
     * @throws IllegalArgumentException 冷却时长为零、为负数或超出实现支持的范围
     */
    void start(K key, Duration duration);
}
