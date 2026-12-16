package dev.xtoy.common.os;

import java.util.Locale;
import java.util.Optional;

/**
 * 根据 JVM 的 {@code os.name} 属性探测操作系统。
 */
public final class JvmOperatingSystemDetector implements OperatingSystemDetector {
    private static final String OS_NAME_PROPERTY = "os.name";

    @Override
    public Optional<OperatingSystemInfo> detect() {
        return fromName(System.getProperty(OS_NAME_PROPERTY, ""));
    }

    static Optional<OperatingSystemInfo> fromName(String rawName) {
        if (rawName.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(OperatingSystemInfo.of(classify(rawName), rawName, OS_NAME_PROPERTY));
    }

    private static OperatingSystem classify(String rawName) {
        String name = rawName.strip().toLowerCase(Locale.ROOT);
        if (name.startsWith("windows")) {
            return OperatingSystem.WINDOWS;
        }
        if (name.startsWith("linux")) {
            return OperatingSystem.LINUX;
        }
        if (name.startsWith("mac") || name.startsWith("darwin")) {
            return OperatingSystem.MACOS;
        }
        return OperatingSystem.OTHER;
    }
}
