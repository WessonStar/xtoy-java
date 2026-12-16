package dev.xtoy.common.algorithm.sort;

import java.util.HashMap;
import java.util.Map;

/**
 * Kendall Tau 距离
 */
public final class XKendallTau {
    /**
     * 插入排序法
     */
    public static class Insertion {
        public static long distance(int[] a, int[] b) {
            if (a == null || b == null || a.length != b.length) {
                throw new IllegalArgumentException();
            }

            int len = a.length;
            if (len == 0) {
                return 0;
            }

            Map<Integer, Integer> rank = new HashMap<>(len);
            for (int i = 0; i < len; i++) {
                rank.put(a[i], i);
            }

            int[] rankB = new int[len];
            for (int i = 0; i < len; i++) {
                rankB[i] = rank.get(b[i]);
            }

            return countInversions(rankB);
        }

        private static long countInversions(int[] source) {
            long count = 0;
            int len = source.length;
            for (int i = 1; i < len; i++) {
                int key = source[i];
                int j = i;
                while (j > 0 && source[j] < source[j - 1]) {
                    source[j] = source[j - 1];
                    j--;
                    count++;
                }
                if (j != i) {
                    source[j] = key;
                }
            }
            return count;
        }
    }

    /**
     * 归并排序法
     */
    public static class Merge {
        public static long distance(int[] a, int[] b) {
            if (a == null || b == null || a.length != b.length) {
                throw new IllegalArgumentException();
            }

            int len = a.length;
            if (len == 0) {
                return 0;
            }

            Map<Integer, Integer> rank = new HashMap<>(len);
            for (int i = 0; i < len; i++) {
                rank.put(a[i], i);
            }

            int[] rankB = new int[len];
            for (int i = 0; i < len; i++) {
                rankB[i] = rank.get(b[i]);
            }

            return countInversions(rankB);
        }

        private static long countInversions(int[] source) {
            int len = source.length;
            int[] aux = new int[len];
            return sortAndCount(source, aux, 0, len - 1);
        }

        private static long sortAndCount(int[] source, int[] aux, int lo, int hi) {
            if (lo >= hi) {
                return 0;
            }

            int mid = lo + (hi - lo) / 2;
            long count = 0;
            count += sortAndCount(source, aux, lo, mid);
            count += sortAndCount(source, aux, mid + 1, hi);
            count += mergeAndCount(source, aux, lo, mid, hi);
            return count;
        }

        private static long mergeAndCount(int[] source, int[] aux, int lo, int mid, int hi) {
            if (hi + 1 - lo >= 0) {
                System.arraycopy(source, lo, aux, lo, hi + 1 - lo);
            }

            int i = lo;
            int j = mid + 1;
            long count = 0;
            for (int k = lo; k <= hi; k++) {
                if (i > mid) {
                    source[k] = aux[j++];
                } else if (j > hi) {
                    source[k] = aux[i++];
                } else if (aux[i] < aux[j]) {
                    source[k] = aux[i++];
                } else {
                    source[k] = aux[j++];
                    count += mid - i + 1;
                }
            }
            return count;
        }
    }
}
