package dev.xtoy.common.cache;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/**
 * 按键访问的缓存。键和值均不能为空。缓存条目可能因容量限制等原因提前被淘汰。
 *
 * @param <K> 缓存键类型
 * @param <V> 缓存值类型
 */
public interface XCache<K, V> {
    /**
     * 读取尚未过期的缓存值。键不存在或条目已过期时返回 {@link Optional#empty()}。
     * 读取失败时由实现抛出异常。
     */
    Optional<V> get(K key);

    /**
     * 命中时返回缓存值。未命中时加载值，有值则按默认过期策略写回缓存。
     * 默认实现的读取、加载和写入是独立操作，同一个键并发未命中时可能重复加载。
     * 加载函数抛出的异常会直接传播，且本次调用不会写入缓存。
     *
     * @param key 缓存键
     * @param loader 未命中时用于加载值的函数，查无结果时返回 {@link Optional#empty()}
     * @return 缓存值或本次加载结果。查无结果时返回 {@link Optional#empty()}，且不写入缓存
     * @throws NullPointerException 键、加载函数或加载函数返回的 {@code Optional} 为 {@code null}
     */
    default Optional<V> getOrLoad(K key, Function<? super K, ? extends Optional<? extends V>> loader) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(loader, "loader");
        return get(key).or(() -> {
            Optional<? extends V> loaded = Objects.requireNonNull(loader.apply(key), "loaded result");
            loaded.ifPresent(value -> put(key, value));
            return loaded;
        });
    }

    /**
     * 写入或替换缓存值，并应用当前缓存的默认过期策略。
     */
    void put(K key, V value);

    /**
     * 写入或替换缓存值，并从本次写入起计算有效期。
     *
     * @param key 缓存键
     * @param value 缓存值
     * @param ttl 有效期，必须为正数
     * @throws IllegalArgumentException 有效期为零、为负数或超出实现支持的范围
     * @throws NullPointerException 键、值或有效期为空
     */
    void put(K key, V value, Duration ttl);

    /**
     * 使指定键的条目失效。条目已经不存在时视为成功。
     */
    void invalidate(K key);
}
