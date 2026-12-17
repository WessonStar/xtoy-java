package dev.xtoy.common.integration.task;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Consumer;

/**
 * 拉取式任务工作者：收到通知后，从任务源批量拉取任务并异步串行处理。
 *
 * <p>每个实例最多有一个执行者负责拉取和处理任务。正常情况下，每轮持续拉取，
 * 直到任务源返回空批次。本轮开始后收到的多次通知合并为一次待处理通知。</p>
 *
 * <p>拉取或处理抛出运行时异常时，结束本轮，如果有待处理通知则继续下一轮。
 * 处理失败或线程中断时，本批次可能还有未处理的任务，能否再次拉取取决于任务源。</p>
 *
 * @param <T> 任务类型
 */
@Slf4j
public class XPullTaskWorker<T> {
    private final WorkerState state = new WorkerState();
    private final XTaskDispatcher taskDispatcher;
    private final XTaskPuller<T> taskPuller;
    private final Consumer<T> taskHandler;

    /**
     * @throws NullPointerException 任一依赖为 {@code null}
     */
    public XPullTaskWorker(XTaskDispatcher taskDispatcher,
                           XTaskPuller<T> taskPuller,
                           Consumer<T> taskHandler) {
        this.taskDispatcher = Objects.requireNonNull(taskDispatcher, "taskDispatcher");
        this.taskPuller = Objects.requireNonNull(taskPuller, "taskPuller");
        this.taskHandler = Objects.requireNonNull(taskHandler, "taskHandler");
    }
    
    /**
     * 通知任务源中可能有任务需要处理。
     *
     * <p>此方法可由多个线程并发调用。空闲时提交异步执行，提交中、排队中或执行中只记录待处理通知。
     * 提交失败、工作线程响应中断或因 {@link Error} 退出时会释放执行权，由后续通知重新提交。
     * 释放前已合并的通知不会触发自动重试。</p>
     *
     * @throws RejectedExecutionException 调度器同步拒绝提交，可再次调用以重试
     */
    public void signalTaskAvailable() {
        if (!state.requestRun()) {
            return;
        }

        CompletableFuture<Void> execution;
        try {
            execution = taskDispatcher.runAsync(this::run);
        } catch (RuntimeException | Error ex) {
            state.release();
            throw ex;
        }
        // 接受提交后，由执行线程释放执行权。Future 回调只负责记录执行异常。
        execution.exceptionally(failure -> {
            log.error("Task worker stopped unexpectedly.", failure);
            return null;
        });
    }

    private void run() {
        while (true) {
            boolean interrupted = Thread.currentThread().isInterrupted();
            if (!state.beginRoundOrRelease(interrupted)) {
                return;
            }

            try {
                while (!Thread.currentThread().isInterrupted()) {
                    boolean processed = pullAndProcessBatch();
                    if (!processed) {
                        break;
                    }
                }
            } catch (RuntimeException ex) {
                log.error("Failed to pull or handle tasks. The current batch was stopped.", ex);
            } catch (Error error) {
                state.release();
                throw error;
            }
        }
    }

    private boolean pullAndProcessBatch() {
        List<T> tasks = taskPuller.pull();
        if (CollectionUtils.isEmpty(tasks)) {
            return false;
        }

        for (T task : tasks) {
            if (Thread.currentThread().isInterrupted()) {
                break;
            }
            taskHandler.accept(task);
        }
        return true;
    }

    /**
     * 管理调度权和待处理通知，确保并发调用时对两者的检查和更新作为一个整体完成。
     */
    private static final class WorkerState {
        // 已取得调度权，涵盖提交、排队和执行阶段。
        private boolean active;
        // 有一条尚未被处理轮次消费的通知。
        private boolean pending;

        /**
         * 记录通知，并在空闲时取得调度权。
         *
         * @return 本次调用是否应提交调度
         */
        private synchronized boolean requestRun() {
            pending = true;
            if (active) {
                return false;
            }
            active = true;
            return true;
        }

        /**
         * 原子地消费待处理通知或释放执行权。中断时保留待处理通知。
         *
         * @param interrupted 执行线程是否已观察到中断
         * @return 是否应开始新一轮处理
         */
        private synchronized boolean beginRoundOrRelease(boolean interrupted) {
            if (interrupted || !pending) {
                active = false;
                return false;
            }
            pending = false;
            return true;
        }

        /**
         * 在提交失败或执行异常退出时释放执行权，保留待处理通知。
         */
        private synchronized void release() {
            active = false;
        }
    }
}
