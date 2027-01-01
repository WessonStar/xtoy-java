package dev.xtoy.common.identifier;

import java.util.UUID;

/**
 * UUID v4 ID 生成器，线程安全。
 */
public final class XUuidV4IdGenerator implements XIdGenerator<String> {
    private static final XUuidV4IdGenerator STANDARD = new XUuidV4IdGenerator(true);
    private static final XUuidV4IdGenerator COMPACT = new XUuidV4IdGenerator(false);

    private final boolean withHyphen;

    private XUuidV4IdGenerator(boolean withHyphen) {
        this.withHyphen = withHyphen;
    }

    /**
     * 标准 36 位 UUID 字符串，保留连字符。
     */
    public static XUuidV4IdGenerator standard() {
        return STANDARD;
    }

    /**
     * 紧凑 32 位 UUID 字符串，去除连字符。
     */
    public static XUuidV4IdGenerator compact() {
        return COMPACT;
    }

    @Override
    public String generate() {
        String id = UUID.randomUUID().toString();
        return withHyphen ? id : id.replace("-", "");
    }
}
