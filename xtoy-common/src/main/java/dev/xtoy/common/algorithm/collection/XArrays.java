package dev.xtoy.common.algorithm.collection;

import java.util.concurrent.ThreadLocalRandom;

public final class XArrays {
    private XArrays() {}

    /**
     * Fisher–Yates 洗牌
     */
    public static void shuffle(int[] source) {
        int len = source.length;
        for (int i = len - 1; i > 0; i--) {
            int j = ThreadLocalRandom.current().nextInt(i + 1);
            int tmp = source[i];
            source[i] = source[j];
            source[j] = tmp;
        }
    }

    /**
     * 交换元素
     */
    public static void swap(int[] source, int i, int j) {
        int tmp = source[i];
        source[i] = source[j];
        source[j] = tmp;
    }
}
