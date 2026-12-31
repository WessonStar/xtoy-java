package dev.xtoy.common.security.jwt;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 基于内存的静态密钥解析器：维护一把默认密钥和若干按 {@code kid} 索引的密钥。
 * <p>
 * 令牌头部带 {@code kid} 时只匹配注册过的同 kid 密钥，不做回退；不带 {@code kid} 时使用默认密钥。
 */
public final class XStaticJwtKeyResolver implements XJwtKeyResolver {

    private final XJwtKey defaultKey;
    private final Map<String, XJwtKey> keyed;

    private XStaticJwtKeyResolver(Builder builder) {
        this.defaultKey = builder.defaultKey;
        this.keyed = Map.copyOf(builder.keyed);
    }

    public static Builder builder() {
        return new Builder();
    }

    /**
     * 仅配置一把默认密钥。
     */
    public static XStaticJwtKeyResolver of(XJwtKey key) {
        return builder().defaultKey(key).build();
    }

    @Override
    public XJwtKey signingKey(XJwtAlgorithm algorithm, String keyId) {
        XJwtKey key = keyId == null ? defaultKey : keyed.get(keyId);
        return key != null && key.algorithm() == algorithm ? key : null;
    }

    @Override
    public List<XJwtKey> verificationKeys(XJwtAlgorithm algorithm, String keyId) {
        if (keyId != null) {
            XJwtKey key = keyed.get(keyId);
            return key != null && key.algorithm() == algorithm ? List.of(key) : List.of();
        }
        if (defaultKey != null) {
            return defaultKey.algorithm() == algorithm ? List.of(defaultKey) : List.of();
        }
        return keyed.values().stream().filter(key -> key.algorithm() == algorithm).toList();
    }

    public static final class Builder {

        private XJwtKey defaultKey;
        private final Map<String, XJwtKey> keyed = new LinkedHashMap<>();

        private Builder() {
        }

        /**
         * @param key 默认密钥，令牌不带 {@code kid} 时使用
         */
        public Builder defaultKey(XJwtKey key) {
            this.defaultKey = Objects.requireNonNull(key, "key");
            return this;
        }

        /**
         * @param key 带 {@code kid} 的密钥，{@code keyId} 不能为空
         */
        public Builder key(XJwtKey key) {
            Objects.requireNonNull(key, "key");
            if (key.keyId() == null) {
                throw new IllegalArgumentException("keyId is required for keyed key");
            }
            this.keyed.put(key.keyId(), key);
            return this;
        }

        public XStaticJwtKeyResolver build() {
            if (defaultKey == null && keyed.isEmpty()) {
                throw new IllegalStateException("at least one key is required");
            }
            return new XStaticJwtKeyResolver(this);
        }
    }
}
