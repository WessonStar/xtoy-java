package dev.xtoy.common.algorithm.structure;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class XMedianFinderTest {
    @Test
    void rejectsFindingMedianBeforeAnyNumbersAreAdded() {
        XMedianFinder finder = new XMedianFinder();

        assertThrows(IllegalStateException.class, finder::findMedian);
    }

    @Test
    void findsMedianForOddAndEvenCountsWithoutOverflow() {
        XMedianFinder finder = new XMedianFinder();
        finder.addNum(Integer.MAX_VALUE);
        finder.addNum(Integer.MAX_VALUE - 1);

        assertEquals(Integer.MAX_VALUE - 0.5, finder.findMedian());

        finder.addNum(Integer.MIN_VALUE);
        assertEquals(Integer.MAX_VALUE - 1.0, finder.findMedian());
    }
}
