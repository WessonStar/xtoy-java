package dev.xtoy.business.infrastructure.auth;

import dev.xtoy.business.infrastructure.auth.exception.OneClickLoginProviderException;
import dev.xtoy.business.infrastructure.auth.model.PhoneNumberExchangeResult;
import dev.xtoy.business.infrastructure.base.IdentifiedGateway;

/**
 * 一键登录网关
 */
public interface OneClickLoginGateway extends IdentifiedGateway {
    /**
     * 用一键登录令牌向供应商换取本机号码。
     *
     * @param token 客户端从一键登录 SDK 获取的令牌，不能为空白
     * @return 兑换成功时返回手机号，供应商明确判定令牌无效、过期或已使用时返回令牌被拒绝
     * @throws OneClickLoginProviderException 供应商调用失败，例如请求超时、网络错误、服务异常或服务端凭据错误
     */
    PhoneNumberExchangeResult exchangeForPhoneNumber(String token);
}
