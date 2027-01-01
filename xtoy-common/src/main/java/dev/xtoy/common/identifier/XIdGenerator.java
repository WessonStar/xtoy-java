package dev.xtoy.common.identifier;

/**
 * ID 生成器。
 * <p>
 * 实现必须线程安全。
 *
 * @param <T> ID 类型
 */
public interface XIdGenerator<T> {

    /**
     * 生成一个 ID。
     *
     * @return 生成的 ID
     */
    T generate();
}
