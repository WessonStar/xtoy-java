package dev.xtoy.common.algorithm.structure;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 有界缓冲，FIFO
 */
public class XBoundedBuffer<E> {
    private final Queue<E> queue;
    private final int capacity;

    private final Lock lock = new ReentrantLock();
    private final Condition notFull = lock.newCondition();
    private final Condition notEmpty = lock.newCondition();

    public XBoundedBuffer(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive");
        }

        this.queue = new ArrayDeque<>(capacity);
        this.capacity = capacity;
    }

    /**
     * 放入一个元素。如果缓冲区满了，阻塞等待释放空间。
     * @param element
     * @throws InterruptedException
     */
    public void put(E element) throws InterruptedException {
        lock.lock();
        try {
            while (isFull()) {
                notFull.await();
            }

            this.queue.offer(element);
            notEmpty.signal();
        } finally {
            lock.unlock();
        }
    }

    /**
     * 取出一个元素。如果缓冲区空了，阻塞等待新的元素。
     * @return
     * @throws InterruptedException
     */
    public E take() throws InterruptedException {
        lock.lock();
        try {
            while (isEmpty()) {
                notEmpty.await();
            }

            E element = queue.poll();
            notFull.signal();
            return element;
        } finally {
            lock.unlock();
        }
    }

    private boolean isFull() {
        return this.queue.size() >= capacity;
    }

    private boolean isEmpty() {
        return this.queue.isEmpty();
    }

    /**
     * 获取缓冲区大小
     */
    public int size() {
        lock.lock();
        try {
            return this.queue.size();
        } finally {
            lock.unlock();
        }
    }
}
