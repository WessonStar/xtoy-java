package dev.xtoy.common.algorithm.sort;

/**
 * 归并排序
 */
public final class XMergeSort {
    /**
     * 自顶向下的归并
     */
    public static void sort(int[] source) {
        if (source == null) {
            throw new IllegalArgumentException();
        }

        int len = source.length;
        if (len < 2) {
            return;
        }

        int[] aux = new int[len];
        sort(source, aux, 0, len - 1);
    }

    private static void sort(int[] source, int[] aux, int lo, int hi) {
        if (lo >= hi) {
            return;
        }

        int mid = lo + (hi - lo) / 2;
        sort(source, aux, lo, mid);
        sort(source, aux, mid + 1, hi);
        merge(source, aux, lo, mid, hi);
    }

    private static void merge(int[] source, int[] aux, int lo, int mid, int hi) {
        if (hi + 1 - lo >= 0) {
            System.arraycopy(source, lo, aux, lo, hi + 1 - lo);
        }

        int i = lo;
        int j = mid + 1;
        for (int k = lo; k <= hi; k++) {
            if (i > mid) {
                source[k] = aux[j++];
            } else if (j > hi) {
                source[k] = aux[i++];
            } else if (aux[i] < aux[j]) {
                source[k] = aux[i++];
            } else {
                source[k] = aux[j++];
            }
        }
    }

    /**
     * 自底向上的归并
     */
    public static final class MergeBU {

        public static void sort(int[] source) {
            if (source == null) {
                throw new IllegalArgumentException();
            }

            int len = source.length;
            if (len < 2) {
                return;
            }

            int[] aux = new int[len];
            for (int interval = 1; interval < len; interval *= 2) {
                for (int lo = 0; lo < len; lo += interval * 2) {
                    int mid = lo + interval - 1;
                    int hi = Math.min(lo + interval + interval - 1, len - 1);
                    XMergeSort.merge(source, aux, lo, mid, hi);
                }
            }
        }
    }
}
