package dev.xtoy.common.identifier;

import java.util.List;

/**
 * 批量 ID 生成器。
 *
 * @param <T> ID 类型
 */
public interface XBatchIdGenerator<T> extends XIdGenerator<T> {

    /**
     * 生成指定数量、互不相同的 ID。
     *
     * @param count 生成数量，必须大于 0
     * @return 长度为 count 的 ID 列表
     * @throws IllegalArgumentException count 不大于 0
     * @throws XIdGeneratorException 无法生成足够的互异 ID
     */
    List<T> generateBatch(int count);
}
