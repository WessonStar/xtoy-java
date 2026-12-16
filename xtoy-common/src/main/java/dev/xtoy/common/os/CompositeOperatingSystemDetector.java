package dev.xtoy.common.os;

import java.util.List;
import java.util.Optional;

/**
 * 按优先级组合操作系统探测来源。
 */
public final class CompositeOperatingSystemDetector implements OperatingSystemDetector {
    private final List<OperatingSystemDetector> detectors;

    public CompositeOperatingSystemDetector(List<? extends OperatingSystemDetector> detectors) {
        this.detectors = List.copyOf(detectors);
    }

    /**
     * 返回首个已识别的结果，其次是首个 {@link OperatingSystem#OTHER}，最后是空结果。
     */
    @Override
    public Optional<OperatingSystemInfo> detect() {
        Optional<OperatingSystemInfo> fallback = Optional.empty();
        for (OperatingSystemDetector detector : detectors) {
            Optional<OperatingSystemInfo> result = detector.detect();
            if (result.isEmpty()) {
                continue;
            }
            if (result.get().operatingSystem() != OperatingSystem.OTHER) {
                return result;
            }
            if (fallback.isEmpty()) {
                fallback = result;
            }
        }
        return fallback;
    }
}
