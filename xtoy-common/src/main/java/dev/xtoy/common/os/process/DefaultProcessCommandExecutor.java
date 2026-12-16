package dev.xtoy.common.os.process;

import dev.xtoy.common.os.JvmOperatingSystemDetector;
import dev.xtoy.common.os.OperatingSystem;
import dev.xtoy.common.os.OperatingSystemDetector;
import dev.xtoy.common.os.OperatingSystemInfo;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;


@Slf4j
public class DefaultProcessCommandExecutor implements ProcessCommandExecutor {
    /**
     * 默认执行器，适合大多数轻量命令执行场景。
     */
    public static final ProcessCommandExecutor DEFAULT = new DefaultProcessCommandExecutor(4);

    private final int processLogTailSize;
    private final int summaryMaxLength;
    private final long logReaderWaitTimeout;
    private final TimeUnit logReaderWaitUnit;
    private final long stopProcessWaitTimeout;
    private final TimeUnit stopProcessWaitUnit;
    private final String logReaderThreadPrefix;
    private final ExecutorService logReaderExecutor;
    private final OperatingSystemDetector operatingSystemDetector;

    public DefaultProcessCommandExecutor(int logReaderThreadCount) {
        this(logReaderThreadCount, new JvmOperatingSystemDetector());
    }

    public DefaultProcessCommandExecutor(int logReaderThreadCount, OperatingSystemDetector operatingSystemDetector) {
        this(10, 240, logReaderThreadCount, "process-log-reader-",
                2, TimeUnit.SECONDS, 3, TimeUnit.SECONDS, operatingSystemDetector);
    }

    public DefaultProcessCommandExecutor(
            int processLogTailSize, int summaryMaxLength, int logReaderThreadCount,
            String logReaderThreadPrefix, long logReaderWaitTimeout, TimeUnit logReaderWaitUnit,
            long stopProcessWaitTimeout, TimeUnit stopProcessWaitUnit) {
        this(processLogTailSize, summaryMaxLength, logReaderThreadCount, logReaderThreadPrefix,
                logReaderWaitTimeout, logReaderWaitUnit, stopProcessWaitTimeout, stopProcessWaitUnit,
                new JvmOperatingSystemDetector());
    }

    public DefaultProcessCommandExecutor(
            int processLogTailSize, int summaryMaxLength, int logReaderThreadCount,
            String logReaderThreadPrefix, long logReaderWaitTimeout, TimeUnit logReaderWaitUnit,
            long stopProcessWaitTimeout, TimeUnit stopProcessWaitUnit, OperatingSystemDetector operatingSystemDetector) {
        this.operatingSystemDetector = Objects.requireNonNull(operatingSystemDetector, "operatingSystemDetector");
        this.processLogTailSize = processLogTailSize;
        this.summaryMaxLength = summaryMaxLength;
        this.logReaderWaitTimeout = logReaderWaitTimeout;
        this.logReaderWaitUnit = logReaderWaitUnit;
        this.stopProcessWaitTimeout = stopProcessWaitTimeout;
        this.stopProcessWaitUnit = stopProcessWaitUnit;
        this.logReaderThreadPrefix = logReaderThreadPrefix;

        // 进程输出读取任务需要尽快启动，使用 SynchronousQueue 避免在队列中排队。
        this.logReaderExecutor = new ThreadPoolExecutor(
                0,
                logReaderThreadCount,
                60,
                TimeUnit.SECONDS,
                new SynchronousQueue<>(),
                new ProcessLogReaderThreadFactory(logReaderThreadPrefix));
    }

    /**
     * 在 Windows 上使用 PowerShell，在其他系统或无探测结果时使用 Bash。
     */
    @Override
    public ProcessExecResult executeByShell(String command, long timeout, TimeUnit unit) {
        return executeInternal(() -> {
            OperatingSystem operatingSystem = operatingSystemDetector.detect()
                    .map(OperatingSystemInfo::operatingSystem)
                    .orElse(OperatingSystem.OTHER);
            ProcessBuilder processBuilder = new ProcessBuilder(ShellCommandResolver.arguments(operatingSystem, command));
            processBuilder.redirectErrorStream(true);
            return processBuilder;
        }, summarizeCommand(command), timeout, unit);
    }

    @Override
    public ProcessExecResult execute(List<String> command, long timeout, TimeUnit unit) {
        return executeInternal(() -> {
            ProcessBuilder processBuilder = new ProcessBuilder(command);
            processBuilder.redirectErrorStream(true);
            return processBuilder;
        }, summarizeCommand(String.join(" ", command)), timeout, unit);
    }

    private ProcessExecResult executeInternal(
            ProcessBuilderProvider processBuilderProvider, String commandSummary, long timeout, TimeUnit unit) {
        long startTime = System.currentTimeMillis();
        String execId = UUID.randomUUID().toString().substring(0, 8);
        log.info("Start exec command. execId: {}, timeout: {} {}, command: {}", execId, timeout,
                unit.name().toLowerCase(Locale.ROOT), commandSummary);

        Process process = null;
        BoundedLogBuffer outputTail = new BoundedLogBuffer(processLogTailSize);
        Future<?> outputReader = null;
        try {
            ProcessBuilder processBuilder = processBuilderProvider.get();
            process = processBuilder.start();
            outputReader = startProcessLogReader(process.getInputStream(), outputTail);

            boolean finished = process.waitFor(timeout, unit);
            if (!finished) {
                long costMs = System.currentTimeMillis() - startTime;
                log.error("Exec command timeout. execId: {}, costMs: {}, command: {}, tailLogs: {}",
                        execId, costMs, commandSummary, outputTail.snapshot());
                stopProcess(process);
                waitLogReader(outputReader, execId);
                return new ProcessExecResult(false, true, -1, costMs);
            }

            int exitCode = process.exitValue();
            waitLogReader(outputReader, execId);
            long costMs = System.currentTimeMillis() - startTime;
            if (exitCode != 0) {
                log.warn("Exec command failed. execId: {}, costMs: {}, exitCode: {}, command: {}, tailLogs: {}",
                        execId, costMs, exitCode, commandSummary, outputTail.snapshot());
                return new ProcessExecResult(false, false, exitCode, costMs);
            }

            log.info("Exec command success. execId: {}, costMs: {}, exitCode: {}, command: {}",
                    execId, costMs, exitCode, commandSummary);
            return new ProcessExecResult(true, false, exitCode, costMs);
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            long costMs = System.currentTimeMillis() - startTime;
            log.warn("Exec command error. execId: {}, command: {}, msg: {}, tailLogs: {}",
                    execId, commandSummary, e.getMessage(), outputTail.snapshot(), e);
            return new ProcessExecResult(false, false, -1, costMs);
        } finally {
            if (process != null) {
                try {
                    process.getOutputStream().close();
                } catch (IOException e) {
                    log.warn("Close process output stream error. execId: {}", execId, e);
                }
            }
        }
    }

    /**
     * 异步读取进程输出，只保留尾部若干行日志。
     */
    private Future<?> startProcessLogReader(InputStream inputStream, BoundedLogBuffer outputTail) {
        try {
            return logReaderExecutor.submit(() -> {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        outputTail.add(line);
                    }
                } catch (IOException e) {
                    outputTail.add("log-reader-error: " + e.getMessage());
                }
            });
        } catch (RejectedExecutionException e) {
            outputTail.add("log-reader-rejected: executor is busy");
            log.error("Reject process log reader task. threadPrefix: {}, tailSize: {}",
                    logReaderThreadPrefix, processLogTailSize, e);
            throw e;
        }
    }

    /**
     * 等待日志读取任务结束，避免进程已退出但尾部日志尚未消费完成。
     */
    private void waitLogReader(Future<?> outputReader, String execId) {
        if (outputReader == null) {
            return;
        }
        try {
            outputReader.get(logReaderWaitTimeout, logReaderWaitUnit);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Interrupted while waiting process log reader. execId: {}", execId, e);
        } catch (Exception e) {
            log.warn("Process log reader finished abnormally. execId: {}", execId, e);
        }
    }

    /**
     * 优雅终止进程；如果未在限定时间内退出，则强制销毁。
     */
    private void stopProcess(Process process) {
        process.destroy();
        try {
            if (!process.waitFor(stopProcessWaitTimeout, stopProcessWaitUnit)) {
                process.destroyForcibly();
                process.waitFor(stopProcessWaitTimeout, stopProcessWaitUnit);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            process.destroyForcibly();
        }
    }

    /**
     * 将命令压缩为适合日志记录的摘要文本，避免输出过长。
     */
    private String summarizeCommand(String command) {
        String normalizedCommand = command.replaceAll("\\s+", " ").trim();
        return normalizedCommand.length() <= summaryMaxLength
                ? normalizedCommand
                : normalizedCommand.substring(0, summaryMaxLength) + "...";
    }

    @FunctionalInterface
    private interface ProcessBuilderProvider {
        ProcessBuilder get();
    }

    /**
     * 为日志读取线程生成稳定、可辨识的线程名。
     */
    private static final class ProcessLogReaderThreadFactory implements ThreadFactory {
        private final String threadPrefix;
        private final AtomicInteger threadNumber = new AtomicInteger(1);

        private ProcessLogReaderThreadFactory(String threadPrefix) {
            this.threadPrefix = threadPrefix;
        }

        @Override
        public Thread newThread(Runnable runnable) {
            Thread thread = new Thread(runnable, threadPrefix + threadNumber.getAndIncrement());
            thread.setDaemon(true);
            return thread;
        }
    }
}
