package dev.xtoy.business.shared.persistence;

import java.util.Objects;

/**
 * 单个字段的排序规则。多字段排序时，按规则在列表中的顺序确定优先级。
 *
 * @param <F> 业务查询支持的排序字段类型
 * @param field 排序字段，不能为空
 * @param direction 排序方向，不能为空
 */
public record SortOrder<F>(F field, Direction direction) {
    public SortOrder {
        Objects.requireNonNull(field, "field");
        Objects.requireNonNull(direction, "direction");
    }

    /**
     * 排序方向。
     */
    public enum Direction {
        ASC,
        DESC
    }
}
