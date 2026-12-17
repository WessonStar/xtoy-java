package dev.xtoy.common.integration.task;

import java.util.List;

/**
 * 任务拉取器
 * @param <T> 任务类型
 */
@FunctionalInterface
public interface XTaskPuller<T> {
    /**
     * 拉取一批待处理任务，按列表顺序交给处理器。
     *
     * @return 待处理任务，空列表或 {@code null} 表示本轮没有更多任务
     */
    List<T> pull();
}
