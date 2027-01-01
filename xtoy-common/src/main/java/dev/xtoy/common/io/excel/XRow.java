package dev.xtoy.common.io.excel;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 弱类型读取的一行，单元格按列索引或表头名称访问。
 *
 * <p>空单元格以及宽松模式下无法解析的值返回 {@code null}。严格模式下无法解析时抛出
 * {@link XExcelException}。按索引访问列时，越界抛出 {@link IndexOutOfBoundsException}；
 * 按表头访问时，表头不存在抛出 {@link IllegalArgumentException}。</p>
 */
public interface XRow {
    /**
     * 该行对应的 Excel 行号，从 1 开始。
     */
    int rowNum();

    /**
     * 该行的列数，通常等于表头列数。
     */
    int columnCount();

    /**
     * 该行所有单元格是否都为空。
     */
    boolean isBlank();

    /**
     * 按列索引读取文本，索引从 0 开始。
     */
    String str(int col);

    /**
     * 按表头读取文本。
     */
    String str(String header);

    /**
     * 按列索引读取整数。
     */
    Integer integer(int col);

    /**
     * 按表头读取整数。
     */
    Integer integer(String header);

    /**
     * 按列索引读取长整数。
     */
    Long longVal(int col);

    /**
     * 按表头读取长整数。
     */
    Long longVal(String header);

    /**
     * 按列索引读取十进制数。
     */
    BigDecimal decimal(int col);

    /**
     * 按表头读取十进制数。
     */
    BigDecimal decimal(String header);

    /**
     * 按列索引读取日期，不含时间部分。
     */
    LocalDate date(int col);

    /**
     * 按表头读取日期，不含时间部分。
     */
    LocalDate date(String header);

    /**
     * 按列索引读取日期时间。
     */
    LocalDateTime dateTime(int col);

    /**
     * 按表头读取日期时间。
     */
    LocalDateTime dateTime(String header);

    /**
     * 返回未经转换的单元格原始值，用于排查转换结果不符合预期的原因。
     */
    Object raw(int col);
}
