package dev.xtoy.common.algorithm.structure;

import java.util.Comparator;
import java.util.PriorityQueue;

/**
 * 中位数查找器
 */
public class XMedianFinder {
    private final PriorityQueue<Integer> lowerHeap;
    private final PriorityQueue<Integer> upperHeap;

    public XMedianFinder() {
        this.lowerHeap = new PriorityQueue<>(
                Comparator.comparingInt((Integer x) -> x).reversed());
        this.upperHeap = new PriorityQueue<>();
    }

    public void addNum(int num) {
        if (lowerHeap.isEmpty() || lowerHeap.peek() >= num) {
            lowerHeap.offer(num);
        } else {
            upperHeap.offer(num);
        }

        if (lowerHeap.size() > upperHeap.size() + 1) {
            upperHeap.offer(lowerHeap.poll());
        }
        if (upperHeap.size() > lowerHeap.size()) {
            lowerHeap.offer(upperHeap.poll());
        }
    }

    public double findMedian() {
        if (lowerHeap.size() > upperHeap.size()) {
            return lowerHeap.peek();
        }

        return ((long)lowerHeap.peek() + upperHeap.peek()) * 1.0 / 2;
    }
}
