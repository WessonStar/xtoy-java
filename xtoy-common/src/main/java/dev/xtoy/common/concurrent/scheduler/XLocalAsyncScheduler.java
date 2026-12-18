package dev.xtoy.common.concurrent.scheduler;

import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.*;
import java.util.stream.Stream;

/**
 * 本地异步调度器
 */
@Slf4j
public class XLocalAsyncScheduler implements XAsyncScheduler, AutoCloseable {
    private final ExecutorService defaultExecutor;
    private final ScheduledExecutorService scheduledExecutor;

    public XLocalAsyncScheduler() {
        final int DEFAULT_CORE_POOL_SIZE = 20;
        final int DEFAULT_MAX_POOL_SIZE = 40;
        final int DEFAULT_QUEUE_CAPACITY = 40;
        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                DEFAULT_CORE_POOL_SIZE,
                DEFAULT_MAX_POOL_SIZE,
                60,
                TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(DEFAULT_QUEUE_CAPACITY),
                new DiscardWithLogPolicy("local-async-default"));
        this(executor, Executors.newScheduledThreadPool(2));
    }

    public XLocalAsyncScheduler(ExecutorService executor,
                                ScheduledExecutorService scheduledExecutor) {
        this.defaultExecutor = executor;
        this.scheduledExecutor = scheduledExecutor;
    }

    @Override
    public CompletableFuture<Void> runAsync(Runnable runnable) {
        return runAsync(runnable, XAsyncRejectStrategy.THROW);
    }

    @Override
    public CompletableFuture<Void> runAsync(Runnable runnable, XAsyncRejectStrategy rejectStrategy) {
        return runAsync(runnable, defaultExecutor, rejectStrategy);
    }

    @Override
    public CompletableFuture<Void> runAsync(Runnable runnable, ExecutorService executor) {
        return runAsync(runnable, executor, XAsyncRejectStrategy.THROW);
    }

    @Override
    public CompletableFuture<Void> runAsync(
            Runnable runnable, ExecutorService executor, XAsyncRejectStrategy rejectStrategy) {
        return runAsyncSafely(XMdcRunnable.wrap(runnable), executor, "runAsync", rejectStrategy);
    }

    @Override
    public CompletableFuture<Void> delayRunAsync(Runnable runnable, long delay, TimeUnit timeUnit) {
        return delayRunAsync(runnable, delay, timeUnit, XAsyncRejectStrategy.THROW);
    }

    @Override
    public CompletableFuture<Void> delayRunAsync(
            Runnable runnable, long delay, TimeUnit timeUnit, XAsyncRejectStrategy rejectStrategy) {
        CompletableFuture<Void> future = new CompletableFuture<>();
        Runnable mdcRunnable = XMdcRunnable.wrap(runnable);
        try {
            scheduledExecutor.schedule(() -> {
                try {
                    defaultExecutor.execute(() -> {
                        try {
                            mdcRunnable.run();
                            future.complete(null);
                        } catch (Throwable t) {
                            future.completeExceptionally(t);
                        }
                    });
                } catch (RejectedExecutionException e) {
                    handleRejectedExecution("delayRunAsync", rejectStrategy, runnable, future, e);
                } catch (Throwable t) {
                    future.completeExceptionally(t);
                }
            }, delay, timeUnit);
        } catch (RejectedExecutionException e) {
            handleRejectedExecution("delayRunAsync", rejectStrategy, runnable, future, e);
        }
        return future;
    }

    @Override
    public void close() {
        Stream.of(defaultExecutor, scheduledExecutor)
                .forEach(executor -> {
                    executor.shutdown();
                    try {
                        if (!executor.awaitTermination(60, TimeUnit.SECONDS)) {
                            executor.shutdownNow();
                        }
                    } catch (InterruptedException e) {
                        executor.shutdownNow();
                        Thread.currentThread().interrupt();
                    }
                });
    }

    private CompletableFuture<Void> runAsyncSafely(
            Runnable runnable, Executor executor, String operation, XAsyncRejectStrategy rejectStrategy) {
        try {
            return CompletableFuture.runAsync(runnable, executor);
        } catch (RejectedExecutionException e) {
            if (rejectStrategy == XAsyncRejectStrategy.DISCARD) {
                log.debug("Async task submit rejected and discarded. operation: {}", operation, e);
                return CompletableFuture.completedFuture(null);
            }
            if (rejectStrategy == XAsyncRejectStrategy.CALLER_RUNS) {
                log.warn("Run async task in caller thread because executor is exhausted. operation: {}", operation, e);
                try {
                    runnable.run();
                    return CompletableFuture.completedFuture(null);
                } catch (Throwable t) {
                    CompletableFuture<Void> future = new CompletableFuture<>();
                    future.completeExceptionally(t);
                    return future;
                }
            }
            throw e;
        }
    }

    private void handleRejectedExecution(
            String operation,
            XAsyncRejectStrategy rejectStrategy,
            Runnable runnable,
            CompletableFuture<Void> future,
            RejectedExecutionException e) {
        if (rejectStrategy == XAsyncRejectStrategy.DISCARD) {
            log.debug("Async task submit rejected and discarded. operation: {}", operation, e);
            future.complete(null);
            return;
        }
        if (rejectStrategy == XAsyncRejectStrategy.CALLER_RUNS) {
            log.warn("Run async task in caller thread because executor is exhausted. operation: {}", operation, e);
            try {
                runnable.run();
                future.complete(null);
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
            return;
        }
        future.completeExceptionally(e);
    }

    private record DiscardWithLogPolicy(String executorName) implements RejectedExecutionHandler {

        @Override
        public void rejectedExecution(Runnable runnable, ThreadPoolExecutor executor) {
            log.warn("Discard async task because executor is exhausted. executor: {}, poolSize: {}, activeCount: {}, queueSize: {}, queueRemainingCapacity: {}, completedTaskCount: {}",
                    executorName,
                    executor.getPoolSize(),
                    executor.getActiveCount(),
                    executor.getQueue().size(),
                    executor.getQueue().remainingCapacity(),
                    executor.getCompletedTaskCount());
            throw new RejectedExecutionException("Executor is exhausted: " + executorName);
        }
    }
}

