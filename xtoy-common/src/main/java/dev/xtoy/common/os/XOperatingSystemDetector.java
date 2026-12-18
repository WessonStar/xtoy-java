package dev.xtoy.common.os;

import java.util.Optional;

/**
 * 探测本机的操作系统。
 */
public interface XOperatingSystemDetector {
    /**
     * 来源没有提供信息时返回空结果。来源报告了名称但类型未识别时，返回包含
     * {@link XOperatingSystem#OTHER} 的结果。
     */
    Optional<XOperatingSystemInfo> detect();
}
