package dev.xtoy.common.os.process;

import dev.xtoy.common.os.OperatingSystem;

import java.util.List;

final class ShellCommandResolver {
    private ShellCommandResolver() {
    }

    static List<String> arguments(OperatingSystem operatingSystem, String command) {
        if (operatingSystem == OperatingSystem.WINDOWS) {
            return List.of("powershell", "-Command", command);
        }
        return List.of("/bin/bash", "-c", command);
    }
}
