package dev.xtoy.business.shared.persistence;

/**
 * 按页码查询的分页参数。
 *
 * @param pageIndex 页码，从 1 开始
 * @param pageSize 每页最多返回的数据项数，必须大于 0
 */
public record PageRequest(int pageIndex, int pageSize) {
    public PageRequest {
        if (pageIndex < 1) {
            throw new IllegalArgumentException("pageIndex must be at least 1");
        }
        if (pageSize < 1) {
            throw new IllegalArgumentException("pageSize must be at least 1");
        }
    }
}
