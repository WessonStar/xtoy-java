package dev.xtoy.common.integration.task;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.RejectedExecutionException;

/**
 * 任务调度器
 */
@FunctionalInterface
public interface XTaskDispatcher {

    /**
     * 提交任务以异步执行一次。正常返回即表示接受提交，调度器须保证任务会启动，
     * 包括在关闭调度器时也须处理已经接受的任务。
     * 提交失败时须在当前调用中抛出异常，此次提交的任务不得启动。
     *
     * @param runnable 待执行的任务
     * @return 非空 Future，随任务执行结束而完成，并反映任务执行抛出的异常
     * @throws RejectedExecutionException 调度器拒绝提交任务
     */
    CompletableFuture<Void> runAsync(Runnable runnable);
}
