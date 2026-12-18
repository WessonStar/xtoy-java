package dev.xtoy.common.concurrent.scheduler;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.atomic.AtomicInteger;

import static dev.xtoy.common.concurrent.scheduler.XAsyncRejectStrategy.CALLER_RUNS;
import static dev.xtoy.common.concurrent.scheduler.XAsyncRejectStrategy.DISCARD;
import static java.util.concurrent.TimeUnit.MILLISECONDS;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XLocalAsyncSchedulerTest {
    private final ExecutorService worker = Executors.newSingleThreadExecutor(
            runnable -> new Thread(runnable, "test-worker"));
    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor(
            runnable -> new Thread(runnable, "test-timer"));
    private final XLocalAsyncScheduler scheduler = new XLocalAsyncScheduler(worker, timer);

    @AfterEach
    void tearDown() {
        MDC.clear();
        scheduler.close();
    }

    @Test
    void runsOnTheDefaultAndExplicitExecutorsWithMdc() throws Exception {
        MDC.put("traceId", "submitted");
        scheduler.runAsync(() -> {
            assertEquals("test-worker", Thread.currentThread().getName());
            assertEquals("submitted", MDC.get("traceId"));
        }).get(5, SECONDS);

        try (ExecutorService explicitExecutor = Executors.newSingleThreadExecutor(
                runnable -> new Thread(runnable, "test-explicit-worker"))) {
            scheduler.runAsync(() -> {
                assertEquals("test-explicit-worker", Thread.currentThread().getName());
                assertEquals("submitted", MDC.get("traceId"));
            }, explicitExecutor).get(5, SECONDS);
        }
        assertEquals("submitted", MDC.get("traceId"));
    }

    @Test
    void passesTheDelayToTheTimerAndRunsOnTheWorkerWithMdc() throws Exception {
        MDC.put("traceId", "submitted");
        long delayMillis = 30;
        long submittedAt = System.nanoTime();
        CompletableFuture<Void> execution = scheduler.delayRunAsync(() -> {
            assertTrue(System.nanoTime() - submittedAt >= MILLISECONDS.toNanos(delayMillis));
            assertEquals("test-worker", Thread.currentThread().getName());
            assertEquals("submitted", MDC.get("traceId"));
        }, delayMillis, MILLISECONDS);
        MDC.put("traceId", "updated");

        assertNull(execution.get(5, SECONDS));
    }

    @Test
    void reportsTaskFailuresThroughBothFutures() {
        IllegalStateException failure = new IllegalStateException("Task failed");
        Runnable task = () -> {
            throw failure;
        };

        assertSame(failure, failureOf(scheduler.runAsync(task)));
        assertSame(failure, failureOf(scheduler.delayRunAsync(task, 0, SECONDS)));
    }

    @Test
    void appliesImmediateRejectionStrategies() throws Exception {
        worker.shutdown();
        AtomicInteger executions = new AtomicInteger();

        assertThrows(RejectedExecutionException.class, () -> scheduler.runAsync(executions::incrementAndGet));
        assertNull(scheduler.runAsync(executions::incrementAndGet, DISCARD).get(5, SECONDS));
        assertEquals(0, executions.get());

        Thread caller = Thread.currentThread();
        IllegalStateException failure = new IllegalStateException("Fallback task failed");
        assertSame(failure, failureOf(scheduler.runAsync(() -> {
            assertSame(caller, Thread.currentThread());
            throw failure;
        }, CALLER_RUNS)));
    }

    @Test
    void appliesRejectionStrategiesWhenTheTimerRejectsSubmission() throws Exception {
        timer.shutdown();
        AtomicInteger executions = new AtomicInteger();

        assertInstanceOf(RejectedExecutionException.class,
                failureOf(scheduler.delayRunAsync(executions::incrementAndGet, 0, SECONDS)));
        assertNull(scheduler.delayRunAsync(executions::incrementAndGet, 0, SECONDS, DISCARD).get(5, SECONDS));
        assertEquals(0, executions.get());

        Thread caller = Thread.currentThread();
        scheduler.delayRunAsync(() -> assertSame(caller, Thread.currentThread()), 0, SECONDS, CALLER_RUNS)
                .get(5, SECONDS);
    }

    @Test
    void appliesRejectionStrategiesWhenTheWorkerRejectsADelayedTask() throws Exception {
        worker.shutdown();
        AtomicInteger executions = new AtomicInteger();

        assertInstanceOf(RejectedExecutionException.class,
                failureOf(scheduler.delayRunAsync(executions::incrementAndGet, 0, SECONDS)));
        assertNull(scheduler.delayRunAsync(executions::incrementAndGet, 0, SECONDS, DISCARD).get(5, SECONDS));
        assertEquals(0, executions.get());

        scheduler.delayRunAsync(() -> assertEquals("test-timer", Thread.currentThread().getName()),
                0, SECONDS, CALLER_RUNS).get(5, SECONDS);
    }

    @Test
    void closesBothExecutors() throws Exception {
        scheduler.runAsync(() -> {}).get(5, SECONDS);
        scheduler.delayRunAsync(() -> {}, 0, SECONDS).get(5, SECONDS);

        scheduler.close();

        assertTrue(worker.isTerminated());
        assertTrue(timer.isTerminated());
    }

    private static Throwable failureOf(CompletableFuture<Void> execution) {
        return assertThrows(ExecutionException.class, () -> execution.get(5, SECONDS)).getCause();
    }
}
