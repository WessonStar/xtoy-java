package dev.xtoy.business.shared.persistence;

import java.util.Collection;
import java.util.List;

/**
 * 按标识存取业务实体的仓储。
 *
 * @param <E> 实体类型
 * @param <I> 实体标识类型
 */
public interface EntityRepository<E, I> {
    /**
     * 新增单个实体。实体标识已存在或新增失败时抛出异常。
     *
     * @param entity 要新增的实体
     */
    void add(E entity);

    /**
     * 新增集合中的所有实体。实现应说明写入的原子性和部分失败时的行为。
     *
     * @param entities 要新增的实体集合
     */
    void addAll(Collection<E> entities);

    /**
     * 根据实体自身的标识更新对应的已有实体。对应实体不存在时跳过更新。
     *
     * @param entity 包含标识和更新数据的实体
     */
    void update(E entity);

    /**
     * 根据各实体自身的标识批量更新对应的已有实体，跳过标识不存在的实体。
     * 实现应说明批量更新的原子性和部分失败时的行为。
     *
     * @param entities 包含标识和更新数据的实体集合
     */
    void updateAll(Collection<E> entities);

    /**
     * 根据标识删除实体。对应实体不存在时直接返回。
     * 删除成功后，该实体从本仓储的查询结果中移除。
     *
     * @param id 要删除的实体标识
     */
    void deleteById(I id);

    /**
     * 根据一组标识批量删除实体，跳过不存在的标识。删除成功后，已删除的实体从本仓储的查询结果中移除。
     *
     * @param ids 要删除的实体标识集合
     */
    void deleteByIds(Collection<I> ids);

    /**
     * 根据标识查询单个实体。
     *
     * @param id 要查询的实体标识
     * @return 找到的实体，实体不存在时返回 {@code null}
     */
    E findById(I id);

    /**
     * 根据一组标识查询实体。同一标识重复出现时，最多返回一个对应实体。结果顺序不保证。
     *
     * @param ids 要查询的实体标识集合
     * @return 找到的实体列表，均未找到时返回空列表
     */
    List<E> findByIds(Collection<I> ids);
}
