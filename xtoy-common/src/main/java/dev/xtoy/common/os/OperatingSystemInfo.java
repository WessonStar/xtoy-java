package dev.xtoy.common.os;

import java.util.Objects;

/**
 * 某个探测来源报告的操作系统信息。
 */
public final class OperatingSystemInfo {
    private final OperatingSystem operatingSystem;
    private final String rawName;
    private final String source;

    private OperatingSystemInfo(OperatingSystem operatingSystem, String rawName, String source) {
        this.operatingSystem = Objects.requireNonNull(operatingSystem, "operatingSystem");
        this.rawName = Objects.requireNonNull(rawName, "rawName");
        this.source = Objects.requireNonNull(source, "source");
    }

    public static OperatingSystemInfo of(OperatingSystem operatingSystem, String rawName, String source) {
        return new OperatingSystemInfo(operatingSystem, rawName, source);
    }

    public OperatingSystem operatingSystem() {
        return operatingSystem;
    }

    public String rawName() {
        return rawName;
    }

    public String source() {
        return source;
    }
}
