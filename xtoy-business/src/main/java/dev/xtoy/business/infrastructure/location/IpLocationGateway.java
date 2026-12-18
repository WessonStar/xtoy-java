package dev.xtoy.business.infrastructure.location;

import dev.xtoy.business.infrastructure.base.IdentifiedGateway;
import dev.xtoy.business.infrastructure.location.exception.IpLocationProviderException;
import dev.xtoy.business.infrastructure.location.model.IpLocation;

import java.net.InetAddress;
import java.util.Optional;

/**
 * 通过供应商服务查询 IP 地址的大致地理位置。
 */
public interface IpLocationGateway extends IdentifiedGateway {
    /**
     * 同步查询指定 IP 地址的地理位置。实现应始终向供应商传入该地址。
     *
     * @param ipAddress 要查询的 IPv4 或 IPv6 地址，调用方可用 {@link InetAddress#ofLiteral(String)}
     *                  解析 IP 字面量
     * @return 可用的定位信息，允许部分字段缺失。供应商明确无定位结果时返回 {@link Optional#empty()}
     * @throws NullPointerException IP 地址为空
     * @throws IpLocationProviderException 查询失败，例如超时、鉴权失败、配额耗尽、IP 版本不受支持或响应无法解析
     */
    Optional<IpLocation> locate(InetAddress ipAddress);
}
