package dev.xtoy.common.concurrent.ratelimit;

/**
 * 跨实例共享配额的限流器。同一限流命名空间内，使用同一键的实例共享配额，
 * 配额检查和扣减必须跨实例原子完成。
 *
 * @param <K> 限流键类型
 */
@FunctionalInterface
public interface XDistributedRateLimiter<K> extends XRateLimiter<K> {
}
