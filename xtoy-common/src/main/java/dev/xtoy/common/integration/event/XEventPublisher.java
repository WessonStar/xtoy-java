package dev.xtoy.common.integration.event;

/**
 * 在当前进程内发布应用事件。实现决定同步或异步分发。
 *
 * @param <T> 事件类型
 */
@FunctionalInterface
public interface XEventPublisher<T> {
    /**
     * 将事件交给进程内分发机制。实现应说明发布完成的条件。
     *
     * @param event 要发布的事件，不能为空
     * @throws NullPointerException 事件为空
     */
    void publish(T event);
}
