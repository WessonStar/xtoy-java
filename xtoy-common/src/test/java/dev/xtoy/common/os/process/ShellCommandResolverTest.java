package dev.xtoy.common.os.process;

import dev.xtoy.common.os.OperatingSystem;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ShellCommandResolverTest {
    @ParameterizedTest
    @CsvSource({
            "WINDOWS, powershell, -Command",
            "LINUX, /bin/bash, -c",
            "MACOS, /bin/bash, -c",
            "OTHER, /bin/bash, -c"
    })
    void buildsArgumentsWithoutSplittingTheCommand(OperatingSystem system, String executable, String option) {
        String command = "echo \"hello world\" | other-command 'a b'";

        assertEquals(List.of(executable, option, command), ShellCommandResolver.arguments(system, command));
    }
}
