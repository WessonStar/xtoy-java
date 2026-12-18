package dev.xtoy.business.infrastructure.base;

/**
 * 可通过标识选择实现的网关。
 */
public interface IdentifiedGateway {
    /**
     * @return 稳定、非空白的网关标识，在同类网关的注册范围内唯一
     */
    String getGatewayId();
}
