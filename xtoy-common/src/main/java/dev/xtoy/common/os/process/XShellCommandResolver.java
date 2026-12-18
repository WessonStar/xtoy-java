package dev.xtoy.common.os.process;

import dev.xtoy.common.os.XOperatingSystem;

import java.util.List;

final class XShellCommandResolver {
    private XShellCommandResolver() {
    }

    static List<String> arguments(XOperatingSystem operatingSystem, String command) {
        if (operatingSystem == XOperatingSystem.WINDOWS) {
            return List.of("powershell", "-Command", command);
        }
        return List.of("/bin/bash", "-c", command);
    }
}
