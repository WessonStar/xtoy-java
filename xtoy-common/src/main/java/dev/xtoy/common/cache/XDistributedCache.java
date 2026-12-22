package dev.xtoy.common.cache;

/**
 * 跨进程共享的缓存。使用同一缓存命名空间的应用实例共享条目，
 * 读写一致性和变更可见性由具体实现约定。
 *
 * @param <K> 缓存键类型
 * @param <V> 缓存值类型
 */
public interface XDistributedCache<K, V> extends XCache<K, V> {
}
