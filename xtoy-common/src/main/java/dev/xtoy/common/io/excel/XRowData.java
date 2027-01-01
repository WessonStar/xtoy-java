package dev.xtoy.common.io.excel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 弱类型写入的一行，单元格按列顺序排列。
 *
 * @param cells 单元格值，按列顺序排列；允许包含 {@code null} 表示空单元格
 */
public record XRowData(List<Object> cells) {
    public XRowData {
        Objects.requireNonNull(cells, "cells");
        cells = Collections.unmodifiableList(new ArrayList<>(cells));
    }

    /**
     * 由可变参数构造一行。
     */
    public static XRowData of(Object... cells) {
        Objects.requireNonNull(cells, "cells");
        return new XRowData(Arrays.asList(cells));
    }

    /**
     * 该行的列数。
     */
    public int columnCount() {
        return cells.size();
    }
}
