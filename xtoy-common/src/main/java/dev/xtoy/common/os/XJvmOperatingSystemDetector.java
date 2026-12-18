package dev.xtoy.common.os;

import java.util.Locale;
import java.util.Optional;

/**
 * 根据 JVM 的 {@code os.name} 属性探测操作系统。
 */
public final class XJvmOperatingSystemDetector implements XOperatingSystemDetector {
    private static final String OS_NAME_PROPERTY = "os.name";

    @Override
    public Optional<XOperatingSystemInfo> detect() {
        return fromName(System.getProperty(OS_NAME_PROPERTY, ""));
    }

    static Optional<XOperatingSystemInfo> fromName(String rawName) {
        if (rawName.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(XOperatingSystemInfo.of(classify(rawName), rawName, OS_NAME_PROPERTY));
    }

    private static XOperatingSystem classify(String rawName) {
        String name = rawName.strip().toLowerCase(Locale.ROOT);
        if (name.startsWith("windows")) {
            return XOperatingSystem.WINDOWS;
        }
        if (name.startsWith("linux")) {
            return XOperatingSystem.LINUX;
        }
        if (name.startsWith("mac") || name.startsWith("darwin")) {
            return XOperatingSystem.MACOS;
        }
        return XOperatingSystem.OTHER;
    }
}
