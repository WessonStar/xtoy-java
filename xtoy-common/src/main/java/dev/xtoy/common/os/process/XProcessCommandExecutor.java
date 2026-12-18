package dev.xtoy.common.os.process;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 进程命令执行器
 */
public interface XProcessCommandExecutor {
    /**
     * 通过所选 Shell 执行命令，并返回统一的执行结果。
     */
    XProcessExecResult executeByShell(String command, long timeout, TimeUnit unit);

    /**
     * 直接执行命令（非 shell），适合需要精确保留参数边界的场景。
     */
    XProcessExecResult execute(List<String> command, long timeout, TimeUnit unit);
}
