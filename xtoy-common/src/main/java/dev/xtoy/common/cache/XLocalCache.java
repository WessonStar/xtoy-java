package dev.xtoy.common.cache;

/**
 * 进程内缓存。缓存条目的读取、写入和失效均限于当前进程。
 *
 * @param <K> 缓存键类型
 * @param <V> 缓存值类型
 */
public interface XLocalCache<K, V> extends XCache<K, V> {
}
