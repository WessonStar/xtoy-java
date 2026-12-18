package dev.xtoy.business.infrastructure.auth.model;

import lombok.Getter;

/**
 * 一键登录令牌的兑换结果。
 */
@Getter
public final class PhoneNumberExchangeResult {
    public enum Status {
        SUCCESS,
        TOKEN_REJECTED
    }

    private final Status status;
    /**
     * 兑换成功时的手机号，令牌被拒绝时返回 {@code null}
     */
    private final String phoneNumber;

    private PhoneNumberExchangeResult(Status status, String phoneNumber) {
        this.status = status;
        this.phoneNumber = phoneNumber;
    }

    /**
     * 创建包含手机号的成功结果。
     *
     * @param phoneNumber 供应商返回的手机号，不能为空白
     * @return 兑换成功的结果
     * @throws IllegalArgumentException 手机号为空或空白
     */
    public static PhoneNumberExchangeResult success(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.isBlank()) {
            throw new IllegalArgumentException("phoneNumber must not be blank");
        }
        return new PhoneNumberExchangeResult(Status.SUCCESS, phoneNumber);
    }

    /**
     * 创建供应商明确拒绝令牌的结果。
     *
     * @return 令牌被拒绝的结果
     */
    public static PhoneNumberExchangeResult tokenRejected() {
        return new PhoneNumberExchangeResult(Status.TOKEN_REJECTED, null);
    }

}
