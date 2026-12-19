package dev.xtoy.business.infrastructure.shortlink;

import dev.xtoy.business.infrastructure.base.IdentifiedGateway;
import dev.xtoy.business.infrastructure.shortlink.exception.ShortLinkProviderException;
import dev.xtoy.business.infrastructure.shortlink.model.ShortLinkCreateCmd;
import dev.xtoy.business.infrastructure.shortlink.model.ShortLinkCreateResult;

/**
 * 通过供应商服务创建短链。
 */
public interface ShortLinkGateway extends IdentifiedGateway {
    /**
     * 同步创建指向目标地址的短链。实现应保留目标地址的路径、查询参数和片段。
     * 供应商无法满足显式指定的别名或有效期时，应报告失败。
     *
     * @param cmd 短链创建命令
     * @return 已创建的短链及供应商返回的相关信息
     * @throws NullPointerException 命令为空
     * @throws ShortLinkProviderException 创建失败，例如别名冲突、配额耗尽、请求超时或供应商未返回有效的短链
     */
    ShortLinkCreateResult shorten(ShortLinkCreateCmd cmd);
}
