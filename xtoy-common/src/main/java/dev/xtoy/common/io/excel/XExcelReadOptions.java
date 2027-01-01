package dev.xtoy.common.io.excel;

/**
 * 读取选项，在创建 {@link XExcelReader} 时指定，对该读取入口打开的所有工作表生效。
 *
 * <p>不可变值对象。常用预设见 {@link #STRICT}、{@link #LENIENT}；需要逐项组合时使用
 * {@link #builder()}。</p>
 *
 * @param lenient 宽松模式：无法解析的值返回 {@code null}；{@code false} 时抛出异常
 * @param headRowNumber 表头占用的行数，0 表示没有表头，从第一行起即为数据
 * @param ignoreEmptyRows 是否跳过空行
 */
public record XExcelReadOptions(boolean lenient, int headRowNumber, boolean ignoreEmptyRows) {
    /**
     * 严格模式：单行表头、跳过空行；无法解析的值抛出 {@link XExcelException}。
     */
    public static final XExcelReadOptions STRICT = new XExcelReadOptions(false, 1, true);

    /**
     * 宽松模式：单行表头、跳过空行；无法解析的值返回 {@code null}。
     */
    public static final XExcelReadOptions LENIENT = new XExcelReadOptions(true, 1, true);

    public XExcelReadOptions {
        if (headRowNumber < 0) {
            throw new IllegalArgumentException("headRowNumber must not be negative");
        }
    }

    /**
     * 返回新建的构建器，默认值与 {@link #STRICT} 相同。
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * 返回以当前选项为初值的构建器，便于在已有选项上修改个别字段。
     */
    public Builder toBuilder() {
        return new Builder().lenient(lenient).headRowNumber(headRowNumber).ignoreEmptyRows(ignoreEmptyRows);
    }

    /**
     * {@link XExcelReadOptions} 的构建器，非线程安全。
     */
    public static final class Builder {
        private boolean lenient;
        private int headRowNumber = 1;
        private boolean ignoreEmptyRows = true;

        private Builder() {
        }

        public Builder lenient(boolean lenient) {
            this.lenient = lenient;
            return this;
        }

        public Builder headRowNumber(int headRowNumber) {
            this.headRowNumber = headRowNumber;
            return this;
        }

        public Builder ignoreEmptyRows(boolean ignoreEmptyRows) {
            this.ignoreEmptyRows = ignoreEmptyRows;
            return this;
        }

        /**
         * 构建选项。
         *
         * @throws IllegalArgumentException 表头行数为负数
         */
        public XExcelReadOptions build() {
            return new XExcelReadOptions(lenient, headRowNumber, ignoreEmptyRows);
        }
    }
}
