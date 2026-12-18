package dev.xtoy.common.os;

import java.util.List;
import java.util.Optional;

/**
 * 按优先级组合操作系统探测来源。
 */
public final class XCompositeOperatingSystemDetector implements XOperatingSystemDetector {
    private final List<XOperatingSystemDetector> detectors;

    public XCompositeOperatingSystemDetector(List<? extends XOperatingSystemDetector> detectors) {
        this.detectors = List.copyOf(detectors);
    }

    /**
     * 返回首个已识别的结果，其次是首个 {@link XOperatingSystem#OTHER}，最后是空结果。
     */
    @Override
    public Optional<XOperatingSystemInfo> detect() {
        Optional<XOperatingSystemInfo> fallback = Optional.empty();
        for (XOperatingSystemDetector detector : detectors) {
            Optional<XOperatingSystemInfo> result = detector.detect();
            if (result.isEmpty()) {
                continue;
            }
            if (result.get().operatingSystem() != XOperatingSystem.OTHER) {
                return result;
            }
            if (fallback.isEmpty()) {
                fallback = result;
            }
        }
        return fallback;
    }
}
