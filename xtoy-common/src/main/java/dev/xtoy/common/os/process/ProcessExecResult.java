package dev.xtoy.common.os.process;

/**
 * 进程执行结果
 */
public record ProcessExecResult(boolean success, boolean timedOut, int exitCode, long costMs) {
}
