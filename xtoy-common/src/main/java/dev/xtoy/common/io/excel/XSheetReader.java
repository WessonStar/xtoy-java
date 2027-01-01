package dev.xtoy.common.io.excel;

import java.util.List;
import java.util.NoSuchElementException;

/**
 * 单个工作表的行游标。游标只能前进，不能回退或定位到指定行。
 *
 * @param <T> 行类型：强类型读取时为行模型，弱类型读取时为 {@link XRow}
 */
public interface XSheetReader<T> extends AutoCloseable {
    /**
     * 返回当前工作表的表头，按列顺序排列。工作表没有表头时返回空列表。
     *
     * <p>表头在打开工作表后即可获取。</p>
     */
    List<String> headers();

    /**
     * 判断是否还有下一行。返回 {@code false} 后再次调用仍返回 {@code false}。
     */
    boolean hasNext();

    /**
     * 返回下一行并推进游标。
     *
     * @return 下一行；跳过空行的行为由读取选项决定
     * @throws NoSuchElementException 没有更多行
     * @throws XExcelException 读取或转换失败
     */
    T next();

    /**
     * 返回最近一次 {@link #next()} 返回的行的 Excel 行号，从 1 开始。
     *
     * @throws IllegalStateException 尚未调用过 {@link #next()}
     */
    int rowNum();

    /**
     * 终止当前工作表的读取并释放相关资源。不影响所属 {@link XExcelReader}，可重复调用。
     */
    @Override
    void close();
}
