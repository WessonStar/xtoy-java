package dev.xtoy.common.io.excel;

/**
 * 单个工作表的行写入器。生命周期由所属 {@link XExcelWriter} 管理，不单独关闭。
 *
 * @param <T> 行类型：强类型写入时为行模型，弱类型写入时为 {@link XRowData}
 */
public interface XSheetWriter<T> {
    /**
     * 追加一行。实现可缓冲多行后批量写出，缓冲在 {@link XExcelWriter#finish()} 时落盘。
     *
     * @param row 行数据，不能为空
     * @throws XExcelException 写入失败，或行数据不符合表头列数等约束
     */
    void row(T row);

    /**
     * 按顺序追加多行。
     *
     * @param rows 行数据，不能为空
     */
    default void rows(Iterable<? extends T> rows) {
        for (T row : rows) {
            row(row);
        }
    }
}
