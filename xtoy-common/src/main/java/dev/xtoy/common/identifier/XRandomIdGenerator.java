package dev.xtoy.common.identifier;

import java.security.SecureRandom;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * 基于字符表随机采样的短 ID 生成器，线程安全。
 */
public final class XRandomIdGenerator implements XBatchIdGenerator<String> {
    /**
     * 默认字符表：大小写字母与数字
     */
    public static final String DEFAULT_ALPHABET =
            "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    private final char[] alphabet;
    private final int length;
    private final long space;
    private final UnaryOperator<String> dedupeKey;
    private final SecureRandom random = new SecureRandom();

    public XRandomIdGenerator(int length) {
        this(DEFAULT_ALPHABET, length, UnaryOperator.identity());
    }

    public XRandomIdGenerator(String alphabet, int length) {
        this(alphabet, length, UnaryOperator.identity());
    }

    /**
     * @param alphabet 非空且字符不重复的字符表
     * @param length 短 ID 长度，必须大于 0
     * @param dedupeKey 去重键提取器，键相同的 ID 视为重复；不得为 null 且不得返回 null
     * @throws IllegalArgumentException 字符表为空、包含重复字符、长度不大于 0 或去重键提取器为 null
     */
    public XRandomIdGenerator(String alphabet, int length, UnaryOperator<String> dedupeKey) {
        if (alphabet == null || alphabet.isEmpty()) {
            throw new IllegalArgumentException("alphabet must not be empty");
        }
        if (alphabet.chars().distinct().count() != alphabet.length()) {
            throw new IllegalArgumentException("alphabet must not contain duplicate characters");
        }
        if (length <= 0) {
            throw new IllegalArgumentException("length must be positive");
        }
        if (dedupeKey == null) {
            throw new IllegalArgumentException("dedupeKey must not be null");
        }

        this.alphabet = alphabet.toCharArray();
        this.length = length;
        this.space = spaceOf(this.alphabet.length, length);
        this.dedupeKey = dedupeKey;
    }

    @Override
    public String generate() {
        char[] chars = new char[length];
        for (int i = 0; i < length; i++) {
            chars[i] = alphabet[random.nextInt(alphabet.length)];
        }
        return new String(chars);
    }

    @Override
    public List<String> generateBatch(int count) {
        if (count <= 0) {
            throw new IllegalArgumentException("count must be positive");
        }
        if (count > space) {
            throw new XIdGeneratorException(
                    "可用短 ID 空间不足: count=" + count + ", space=" + space);
        }

        Map<String, String> unique = new LinkedHashMap<>();
        long maxAttempts = Math.max((long) count * 10, 1000);
        long attempts = 0;
        while (unique.size() < count && attempts < maxAttempts) {
            attempts++;
            String id = generate();
            String key = dedupeKey.apply(id);
            if (key == null) {
                throw new IllegalArgumentException("dedupeKey must not return null");
            }
            unique.putIfAbsent(key, id);
        }
        if (unique.size() < count) {
            throw new XIdGeneratorException(
                    "无法生成足够的互异短 ID: count=" + count + ", generated=" + unique.size());
        }
        return List.copyOf(unique.values());
    }

    private static long spaceOf(int alphabetSize, int length) {
        long space = 1;
        for (int i = 0; i < length; i++) {
            if (space > Long.MAX_VALUE / alphabetSize) {
                return Long.MAX_VALUE;
            }
            space *= alphabetSize;
        }
        return space;
    }
}
