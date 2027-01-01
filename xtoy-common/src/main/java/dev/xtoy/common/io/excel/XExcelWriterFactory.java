package dev.xtoy.common.io.excel;

import java.io.OutputStream;
import java.util.Objects;

/**
 * 创建 Excel 写入入口。
 *
 * <p>工厂自身应无状态且线程安全，可作为单例使用；返回的写入入口不保证线程安全。</p>
 */
public interface XExcelWriterFactory {
    /**
     * 新建一个工作簿。调用方将输出流的所有权交给返回的写入入口，完成写入或关闭时一并关闭输出流。
     *
     * @param out 输出流，不能为空
     * @param options 写入选项，不能为空
     * @return 支持强类型与弱类型写入的入口，由调用方关闭或 {@link XExcelWriter#finish()} 结束
     * @throws XExcelException 无法写出
     */
    XTypedExcelWriter open(OutputStream out, XExcelWriteOptions options);

    /**
     * 以默认选项新建一个工作簿，等价于 {@code open(out, XExcelWriteOptions.DEFAULTS)}。
     *
     * @param out 输出流，不能为空
     * @return 支持强类型与弱类型写入的入口，由调用方关闭或 {@link XExcelWriter#finish()} 结束
     * @throws XExcelException 无法写出
     */
    default XTypedExcelWriter open(OutputStream out) {
        return open(Objects.requireNonNull(out, "out"), XExcelWriteOptions.DEFAULTS);
    }
}
