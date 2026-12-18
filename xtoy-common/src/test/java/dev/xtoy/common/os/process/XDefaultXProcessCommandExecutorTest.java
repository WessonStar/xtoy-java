package dev.xtoy.common.os.process;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XDefaultXProcessCommandExecutorTest {
    @Test
    void probesOncePerShellExecutionAndSkipsDetectionForDirectExecution() {
        AtomicInteger calls = new AtomicInteger();
        IllegalStateException failure = new IllegalStateException("Stop before launching a shell");
        XProcessCommandExecutor executor = new XDefaultXProcessCommandExecutor(1, () -> {
            calls.incrementAndGet();
            throw failure;
        });

        assertEquals(0, calls.get());

        Path javaBin = Path.of(System.getProperty("java.home"), "bin");
        Path java = javaBin.resolve("java");
        if (!Files.isRegularFile(java)) {
            java = javaBin.resolve("java.exe");
        }
        assertTrue(executor.execute(List.of(java.toString(), "-version"), 10, TimeUnit.SECONDS).success());
        assertEquals(0, calls.get());

        assertSame(failure, assertThrows(IllegalStateException.class,
                () -> executor.executeByShell("exit 0", 10, TimeUnit.SECONDS)));
        assertEquals(1, calls.get());

        assertSame(failure, assertThrows(IllegalStateException.class,
                () -> executor.executeByShell("exit 0", 10, TimeUnit.SECONDS)));
        assertEquals(2, calls.get());
    }
}
