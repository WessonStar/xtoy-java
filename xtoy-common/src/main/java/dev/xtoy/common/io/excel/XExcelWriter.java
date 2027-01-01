package dev.xtoy.common.io.excel;

import java.util.List;

/**
 * Excel 写入入口，一次打开对应一个输出目标。
 *
 * <p>本接口只提供弱类型写入能力，表头由调用方给出。需要按行模型注解强类型写入时，
 * 使用 {@link XTypedExcelWriter}。</p>
 *
 * <p>写入按工作表逐行追加，不支持回改已写出的行。多个工作表共享同一个写入入口。
 * 本类型不保证线程安全，调用方需独占使用。</p>
 */
public interface XExcelWriter extends AutoCloseable {
    /**
     * 以弱类型创建工作表，表头由调用方给出。
     *
     * @param name 工作表名称，不能为空
     * @param headers 表头，按列顺序排列，不能为空；表头文本不能重复
     * @return 该工作表的写入器，生命周期随本写入入口
     * @throws XExcelException 工作表名称非法或表头重复
     */
    XSheetWriter<XRowData> sheet(String name, List<String> headers);

    /**
     * 结束写入并完成落盘，此后不能再创建工作表或写入行。可重复调用。
     *
     * @throws XExcelException 落盘失败
     */
    void finish();

    /**
     * 未调用过 {@link #finish()} 时先完成写入，再释放底层资源，包括其占用的输出流。可重复调用。
     *
     * @throws XExcelException 落盘失败
     */
    @Override
    void close();
}
