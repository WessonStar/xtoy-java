package dev.xtoy.business.shared.persistence;

import java.util.List;

/**
 * 按页码查询得到的一页结果。
 *
 * @param <T> 数据项类型
 * @param items 当前页的数据项，允许为空列表
 * @param pageIndex 页码，从 1 开始
 * @param pageSize 每页最多返回的数据项数，必须大于 0
 * @param total 满足查询条件的总条数，必须大于或等于 0
 */
public record Page<T>(List<T> items, int pageIndex, int pageSize, long total) {
    public Page {
        if (pageIndex < 1) {
            throw new IllegalArgumentException("pageIndex must be at least 1");
        }
        if (pageSize < 1) {
            throw new IllegalArgumentException("pageSize must be at least 1");
        }
        if (total < 0) {
            throw new IllegalArgumentException("total must be non-negative");
        }
        items = List.copyOf(items);
    }
}
