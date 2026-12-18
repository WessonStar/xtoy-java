package dev.xtoy.common.concurrent.scheduler;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class XMdcRunnableTest {
    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void capturesASnapshotAndClearsItOnTheWorkerThread() throws Exception {
        MDC.put("traceId", "captured");
        Runnable wrapped = XMdcRunnable.wrap(() -> {
            assertEquals("captured", MDC.get("traceId"));
            MDC.put("taskKey", "temporary");
        });
        MDC.put("traceId", "updated");

        try (ExecutorService worker = Executors.newSingleThreadExecutor()) {
            worker.submit(wrapped).get(5, SECONDS);
            worker.submit(() -> {
                assertNull(MDC.get("traceId"));
                assertNull(MDC.get("taskKey"));
            }).get(5, SECONDS);
        }
        assertEquals("updated", MDC.get("traceId"));
    }

    @Test
    void clearsMdcWhenTheDelegateThrows() {
        MDC.put("traceId", "captured");
        IllegalStateException failure = new IllegalStateException("Task failed");
        Runnable wrapped = new XMdcRunnable(() -> {
            assertEquals("captured", MDC.get("traceId"));
            throw failure;
        });

        assertSame(failure, assertThrows(IllegalStateException.class, wrapped::run));
        assertNull(MDC.get("traceId"));
    }

    @Test
    void runsAndCleansUpWithoutACapturedContext() {
        MDC.clear();
        Runnable wrapped = XMdcRunnable.wrap(() -> {
            assertNull(MDC.get("traceId"));
            MDC.put("traceId", "temporary");
        });

        wrapped.run();

        assertNull(MDC.get("traceId"));
    }
}
