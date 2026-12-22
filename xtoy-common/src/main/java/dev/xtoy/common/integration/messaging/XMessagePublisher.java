package dev.xtoy.common.integration.messaging;

/**
 * 应用用于发布事件或消息的接口。实现负责选择分发机制和配置发布路由。
 *
 * @param <T> 消息类型
 */
@FunctionalInterface
public interface XMessagePublisher<T> {
    /**
     * 发布一条事件或消息。实现负责定义返回时机、交付保证和异常传播方式。
     *
     * @param message 要发布的消息，不能为空
     * @throws NullPointerException 消息为空
     */
    void publish(T message);
}
