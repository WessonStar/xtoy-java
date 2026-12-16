package dev.xtoy.common.algorithm.sort;

import dev.xtoy.common.algorithm.collection.XArrays;

/**
 * 快速排序
 */
public final class XQuickSort {

    public static void sort(int[] source) {
        if (source == null) {
            throw new IllegalArgumentException();
        }

        int len = source.length;
        if (len < 2) {
            return;
        }

        XArrays.shuffle(source);
        sort(source, 0, len - 1);
    }

    private static void sort(int[] source, int lo, int hi) {
        if (lo >= hi) {
            return;
        }

        int p = partition(source, lo, hi);
        sort(source, lo, p - 1);
        sort(source, p + 1, hi);
    }

    private static int partition(int[] source, int lo, int hi) {
        int pivot = source[lo];
        int i = lo + 1;
        int j = hi;
        while (true) {
            while (i <= hi && source[i] < pivot) {
                i++;
            }
            while (j > lo && source[j] > pivot) {
                j--;
            }
            if (i >= j) {
                break;
            }

            XArrays.swap(source, i, j);
            i++;
            j--;
        }

        XArrays.swap(source, lo, j);
        return j;
    }

    /**
     * 三向切分
     */
    public static final class Quick3way {

        public static void sort(int[] source) {
            if (source == null) {
                throw new IllegalArgumentException();
            }

            int len = source.length;
            if (len < 2) {
                return;
            }

            XArrays.shuffle(source);
            sort(source, 0, len - 1);
        }

        private static void sort(int[] source, int lo, int hi) {
            if (lo >= hi) {
                return;
            }

            // [lo, lt) < pivot
            // [lt, gt] == pivot
            // (gt, hi] > pivot
            int pivot = source[lo];
            int lt = lo;
            int i = lt + 1;
            int gt = hi;

            while(i <= gt) {
                if (source[i] < pivot) {
                    XArrays.swap(source, lt, i);
                    lt++;
                    i++;
                } else if (source[i] > pivot) {
                    XArrays.swap(source, gt, i);
                    gt--;
                } else {
                    i++;
                }
            }

            sort(source, lo, lt - 1);
            sort(source, gt + 1, hi);
        }
    }
}
