package dev.xtoy.common.io.excel;

import java.util.Objects;

/**
 * 写入选项，在创建 {@link XExcelWriter} 时指定，对该写入入口创建的所有工作表生效。
 *
 * <p>不可变值对象。默认值见 {@link #DEFAULTS}；需要逐项组合时使用 {@link #builder()}。</p>
 *
 * @param format 写出格式
 * @param writeHead 是否写出表头；为 {@code false} 时只写数据行，弱类型写入的表头仍用于确定列顺序
 */
public record XExcelWriteOptions(XExcelFormat format, boolean writeHead) {
    /**
     * 默认选项：xlsx 格式，写出表头。
     */
    public static final XExcelWriteOptions DEFAULTS = new XExcelWriteOptions(XExcelFormat.XLSX, true);

    public XExcelWriteOptions {
        Objects.requireNonNull(format, "format");
    }

    /**
     * 返回新建的构建器，默认值与 {@link #DEFAULTS} 相同。
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * 返回以当前选项为初值的构建器，便于在已有选项上修改个别字段。
     */
    public Builder toBuilder() {
        return new Builder().format(format).writeHead(writeHead);
    }

    /**
     * {@link XExcelWriteOptions} 的构建器，非线程安全。
     */
    public static final class Builder {
        private XExcelFormat format = XExcelFormat.XLSX;
        private boolean writeHead = true;

        private Builder() {
        }

        public Builder format(XExcelFormat format) {
            this.format = Objects.requireNonNull(format, "format");
            return this;
        }

        public Builder writeHead(boolean writeHead) {
            this.writeHead = writeHead;
            return this;
        }

        /**
         * 构建选项。
         */
        public XExcelWriteOptions build() {
            return new XExcelWriteOptions(format, writeHead);
        }
    }
}
