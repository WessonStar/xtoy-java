package dev.xtoy.common.io.excel;

import java.io.InputStream;
import java.util.Objects;

/**
 * 创建 Excel 读取入口。
 *
 * <p>工厂自身应无状态且线程安全，可作为单例使用；返回的读取入口不保证线程安全。</p>
 */
public interface XExcelReaderFactory {
    /**
     * 打开一个工作簿。调用方将输入流的所有权交给返回的读取入口，关闭读取入口时一并关闭输入流。
     *
     * <p>文件格式由实现按流内容自动识别，调用方无需指定。</p>
     *
     * @param in 输入流，不能为空
     * @param options 读取选项，不能为空
     * @return 支持强类型与弱类型读取的入口，由调用方关闭
     * @throws XExcelException 无法读取输入
     */
    XTypedExcelReader open(InputStream in, XExcelReadOptions options);

    /**
     * 以严格模式打开一个工作簿，等价于 {@code open(in, XExcelReadOptions.STRICT)}。
     *
     * @param in 输入流，不能为空
     * @return 支持强类型与弱类型读取的入口，由调用方关闭
     * @throws XExcelException 无法读取输入
     */
    default XTypedExcelReader open(InputStream in) {
        return open(Objects.requireNonNull(in, "in"), XExcelReadOptions.STRICT);
    }
}
