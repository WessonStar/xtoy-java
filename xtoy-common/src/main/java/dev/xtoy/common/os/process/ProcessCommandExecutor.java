package dev.xtoy.common.os.process;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 进程命令执行器
 */
public interface ProcessCommandExecutor {
    /**
     * 通过所选 Shell 执行命令，并返回统一的执行结果。
     */
    ProcessExecResult executeByShell(String command, long timeout, TimeUnit unit);

    /**
     * 直接执行命令（非 shell），适合需要精确保留参数边界的场景。
     */
    ProcessExecResult execute(List<String> command, long timeout, TimeUnit unit);
}
