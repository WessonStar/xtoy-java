package dev.xtoy.common.algorithm.sort;

/**
 * 插入排序
 */
public final class XInsertionSort {

    public static void sort(int[] source) {
        if (source == null) {
            throw new IllegalArgumentException();
        }

        int len = source.length;
        for (int i = 1; i < len; i++) {
            int minVal = source[i];
            int j = i;
            while (j > 0 && source[j - 1] > minVal) {
                source[j] = source[j - 1];
                j--;
            }
            source[j] = minVal;
        }
    }
}
