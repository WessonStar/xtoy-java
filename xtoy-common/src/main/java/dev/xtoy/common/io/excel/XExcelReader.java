package dev.xtoy.common.io.excel;

import java.util.List;

/**
 * Excel 读取入口，一次打开对应一个工作簿。
 *
 * <p>本接口只提供弱类型读取能力，列由运行时表头决定。需要按行模型注解强类型读取时，
 * 使用 {@link XTypedExcelReader}。</p>
 *
 * <p>工作表以游标方式读取，调用方控制消费速度。实现可以按需拉取底层数据，因此适合大文件。
 * 本类型不保证线程安全，调用方需独占使用。</p>
 */
public interface XExcelReader extends AutoCloseable {
    /**
     * 返回工作簿内全部工作表名称，顺序与工作簿中的顺序一致。
     */
    List<String> sheetNames();

    /**
     * 以弱类型行模型打开工作表，列在运行时由表头决定。
     *
     * @param name 工作表名称，不能为空
     * @return 该工作表的行游标，由调用方关闭
     * @throws XExcelException 工作表不存在或无法读取
     */
    XSheetReader<XRow> sheet(String name);

    /**
     * 关闭读取入口并释放底层资源，包括其占用的输入流。可重复调用。
     */
    @Override
    void close();
}
