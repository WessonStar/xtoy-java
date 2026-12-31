package dev.xtoy.common.security.jwt;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import lombok.Builder;

/**
 * JWT 声明集合：RFC 7519 注册的标准声明 + 自定义声明。
 * <p>
 * {@code subject} 与 {@code expiresAt} 为必填，避免出现无法归属或永不过期的令牌。
 *
 * @param issuer 签发方（{@code iss}），可为 {@code null}
 * @param subject 主体（{@code sub}），必填
 * @param audience 受众（{@code aud}），为空表示未指定
 * @param issuedAt 签发时间（{@code iat}），可为 {@code null}
 * @param expiresAt 过期时间（{@code exp}），必填
 * @param notBefore 生效时间（{@code nbf}），可为 {@code null}
 * @param jwtId 令牌唯一标识（{@code jti}），可为 {@code null}
 * @param custom 自定义声明，键不得与注册声明重名；校验还原时整数为 {@link Long}、嵌套对象为 {@link Map}
 */
public record XJwtClaims(String issuer, String subject, List<String> audience,
                        Instant issuedAt, Instant expiresAt, Instant notBefore,
                        String jwtId, Map<String, Object> custom) {

    private static final Set<String> REGISTERED_NAMES =
            Set.of("iss", "sub", "aud", "exp", "nbf", "iat", "jti");

    @Builder
    public XJwtClaims {
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(expiresAt, "expiresAt");
        audience = audience == null ? List.of() : List.copyOf(audience);
        if (custom == null || custom.isEmpty()) {
            custom = Map.of();
        } else {
            for (String name : custom.keySet()) {
                if (REGISTERED_NAMES.contains(name)) {
                    throw new IllegalArgumentException("custom claim must not shadow registered claim: " + name);
                }
            }
            custom = Collections.unmodifiableMap(new LinkedHashMap<>(custom));
        }
    }

    /**
     * @param name 自定义声明名
     * @return 声明值，不存在时为 {@link Optional#empty()}
     */
    public Optional<Object> claim(String name) {
        return Optional.ofNullable(custom.get(name));
    }

    /**
     * @param name 自定义声明名
     * @param type 期望类型
     * @return 类型匹配时返回声明值，否则为 {@link Optional#empty()}
     */
    public <T> Optional<T> claim(String name, Class<T> type) {
        Object value = custom.get(name);
        return type.isInstance(value) ? Optional.of(type.cast(value)) : Optional.empty();
    }
}
