package dev.xtoy.common.integration.task;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XPullTaskWorkerTest {
    @Test
    void rejectsNullDependenciesAtConstruction() {
        XTaskPuller<Integer> puller = List::of;
        QueuedDispatcher dispatcher = new QueuedDispatcher();
        Consumer<Integer> handler = task -> {
        };

        assertEquals("taskPuller", assertThrows(NullPointerException.class,
                () -> new XPullTaskWorker<>(dispatcher, null, handler)).getMessage());
        assertEquals("taskDispatcher", assertThrows(NullPointerException.class,
                () -> new XPullTaskWorker<>(null, puller, handler)).getMessage());
        assertEquals("taskHandler", assertThrows(NullPointerException.class,
                () -> new XPullTaskWorker<>(dispatcher, puller, null)).getMessage());
    }

    @Test
    void drainsBatchesInOrderAndCoalescesSignalsWhileQueued() {
        QueuedDispatcher dispatcher = new QueuedDispatcher();
        Deque<List<Integer>> batches = new ArrayDeque<>(List.of(
                List.of(1, 2), List.of(3), List.of()));
        List<Integer> handled = new ArrayList<>();
        AtomicInteger pulls = new AtomicInteger();
        XPullTaskWorker<Integer> worker = new XPullTaskWorker<>(dispatcher,
                () -> {
                    pulls.incrementAndGet();
                    return batches.removeFirst();
                }, handled::add);

        worker.signalTaskAvailable();
        worker.signalTaskAvailable();
        worker.signalTaskAvailable();

        assertEquals(1, dispatcher.queued.size());
        assertTrue(handled.isEmpty());
        dispatcher.runNext();
        assertEquals(List.of(1, 2, 3), handled);
        assertEquals(3, pulls.get());
        assertTrue(batches.isEmpty());
        assertTrue(dispatcher.queued.isEmpty());
    }

    @Test
    void coalescesConcurrentSignalsDuringAnEmptyPullIntoOneMoreRound() throws Exception {
        QueuedDispatcher dispatcher = new QueuedDispatcher();
        AtomicInteger pulls = new AtomicInteger();
        CompletableFuture<Void> firstPullStarted = new CompletableFuture<>();
        CompletableFuture<Void> finishFirstPull = new CompletableFuture<>();
        List<Integer> handled = new ArrayList<>();
        XPullTaskWorker<Integer> worker = new XPullTaskWorker<>(dispatcher,
                () -> {
                    return switch (pulls.incrementAndGet()) {
                        case 1 -> {
                            firstPullStarted.complete(null);
                            finishFirstPull.join();
                            yield List.of();
                        }
                        case 2 -> List.of(1);
                        default -> List.of();
                    };
                }, handled::add);

        worker.signalTaskAvailable();
        CompletableFuture<Void> execution = CompletableFuture.runAsync(dispatcher::runNext);
        try {
            firstPullStarted.get(5, SECONDS);
            worker.signalTaskAvailable();
            worker.signalTaskAvailable();
            assertTrue(dispatcher.queued.isEmpty());
        } finally {
            finishFirstPull.complete(null);
        }
        execution.get(5, SECONDS);
        assertEquals(List.of(1), handled);
        assertEquals(3, pulls.get());
        assertTrue(dispatcher.queued.isEmpty());
    }

    @Test
    void propagatesSynchronousRejectionAndAllowsAnotherSignalToRetry() {
        QueuedDispatcher dispatcher = new QueuedDispatcher();
        RejectedExecutionException rejection = new RejectedExecutionException("Queue is full");
        AtomicInteger submissions = new AtomicInteger();
        Deque<List<Integer>> batches = new ArrayDeque<>(List.of(List.of(1), List.of()));
        List<Integer> handled = new ArrayList<>();
        XPullTaskWorker<Integer> worker = new XPullTaskWorker<>(runnable -> {
            if (submissions.incrementAndGet() == 1) {
                throw rejection;
            }
            return dispatcher.runAsync(runnable);
        }, batches::removeFirst, handled::add);

        assertSame(rejection, assertThrows(RejectedExecutionException.class, worker::signalTaskAvailable));
        assertTrue(dispatcher.queued.isEmpty());
        assertEquals(2, batches.size());

        worker.signalTaskAvailable();
        assertEquals(2, submissions.get());
        dispatcher.runNext();
        assertEquals(List.of(1), handled);
        assertTrue(batches.isEmpty());
    }

    @Test
    void stopsTheCurrentBatchOnHandlerFailureAndAcceptsAnotherSignal() {
        QueuedDispatcher dispatcher = new QueuedDispatcher();
        Deque<List<Integer>> batches = new ArrayDeque<>(List.of(List.of(1, 2), List.of(3), List.of()));
        List<Integer> handled = new ArrayList<>();
        XPullTaskWorker<Integer> worker = new XPullTaskWorker<>(dispatcher, batches::removeFirst, task -> {
            if (task == 1) {
                throw new IllegalStateException("Cannot handle task");
            }
            handled.add(task);
        });

        worker.signalTaskAvailable();
        dispatcher.runNext();
        assertTrue(handled.isEmpty());
        assertEquals(2, batches.size());

        worker.signalTaskAvailable();
        dispatcher.runNext();
        assertEquals(List.of(3), handled);
        assertTrue(batches.isEmpty());
    }

    @Test
    void releasesExecutionWhenAnErrorCompletesTheFutureExceptionally() {
        QueuedDispatcher dispatcher = new QueuedDispatcher();
        AssertionError failure = new AssertionError("Cannot handle task");
        Deque<List<Integer>> batches = new ArrayDeque<>(List.of(List.of(1), List.of(2), List.of()));
        List<Integer> handled = new ArrayList<>();
        XPullTaskWorker<Integer> worker = new XPullTaskWorker<>(dispatcher, batches::removeFirst, task -> {
            if (task == 1) {
                throw failure;
            }
            handled.add(task);
        });

        worker.signalTaskAvailable();
        dispatcher.runNext();
        assertSame(failure, dispatcher.lastExecution.exceptionNow());

        worker.signalTaskAvailable();
        dispatcher.runNext();
        assertEquals(List.of(2), handled);
        assertTrue(batches.isEmpty());
    }

    private static final class QueuedDispatcher implements XTaskDispatcher {
        private final Deque<Runnable> queued = new ArrayDeque<>();
        private CompletableFuture<Void> lastExecution;

        @Override
        public CompletableFuture<Void> runAsync(Runnable runnable) {
            lastExecution = CompletableFuture.runAsync(runnable, queued::addLast);
            return lastExecution;
        }

        private void runNext() {
            queued.removeFirst().run();
        }
    }
}
