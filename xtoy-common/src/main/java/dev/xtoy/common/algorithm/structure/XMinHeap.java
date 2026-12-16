package dev.xtoy.common.algorithm.structure;

import java.util.Comparator;

/**
 * 最小堆
 */
public class XMinHeap<T> {
    private final Comparator<T> comparator;

    private final T[] heap;
    private int size;

    @SuppressWarnings("unchecked")
    public XMinHeap(int capacity, Comparator<T> comparator) {
        this.heap = (T[])new Object[capacity];
        this.comparator = comparator;
        this.size = 0;
    }

    public void push(T element) {
        if (size == heap.length) {
            throw new IllegalStateException("Heap is full");
        }

        heap[size] = element;
        siftUp(size);
        size++;
    }

    public T pop() {
        if (size == 0) {
            throw new IllegalStateException("Heap is empty");
        }

        T element = heap[0];
        heap[0] = heap[size - 1];
        size--;

        if (size > 0) {
            siftDown(0);
        }
        return element;
    }

    public T peek() {
        if (size == 0) {
            return null;
        }

        return this.heap[0];
    }

    public int size() {
        return this.size;
    }

    private void siftUp(int index) {
        int i = index;
        while (i > 0) {
            int parent = (i - 1) / 2;
            if (comparator.compare(heap[parent], heap[i]) <= 0) {
                break;
            }
            swap(parent, i);
            i = parent;
        }
    }

    private void siftDown(int index) {
        int i = index;
        while (i < size) {
            int left = i * 2 + 1;
            int right = i * 2 + 2;
            int smallest = i;
            if (left < size && comparator.compare(heap[i], heap[left]) > 0) {
                smallest = left;
            }
            if (right < size && comparator.compare(heap[smallest], heap[right]) > 0) {
                smallest = right;
            }

            if (smallest == i) {
                break;
            }
            swap(i, smallest);
            i = smallest;
        }
    }

    private void swap(int i1, int i2) {
        if (i1 == i2) {
            return;
        }

        T tmp = heap[i1];
        heap[i1] = heap[i2];
        heap[i2] = tmp;
    }
}
