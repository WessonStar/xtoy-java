package dev.xtoy.common.io.excel;

/**
 * 支持强类型读取的 Excel 读取入口：在弱类型能力之上，按行模型注解绑定列。
 *
 * <p>通过本接口仍可调用 {@link #sheet(String)} 做弱类型读取。</p>
 */
public interface XTypedExcelReader extends XExcelReader {
    /**
     * 以强类型模型打开工作表，列与字段的对应关系由模型上的注解定义。
     *
     * @param name 工作表名称，不能为空
     * @param type 行模型类型，不能为空
     * @param <T> 行模型类型
     * @return 该工作表的行游标，由调用方关闭
     * @throws XExcelException 工作表不存在、无法读取或行模型定义非法
     */
    <T> XSheetReader<T> sheet(String name, Class<T> type);
}
