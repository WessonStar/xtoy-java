package dev.xtoy.common.io.excel;

/**
 * 支持强类型写入的 Excel 写入入口：在弱类型能力之上，按行模型注解生成表头与列顺序。
 *
 * <p>通过本接口仍可调用 {@link #sheet(String, java.util.List)} 做弱类型写入。</p>
 */
public interface XTypedExcelWriter extends XExcelWriter {
    /**
     * 以强类型模型创建工作表，表头与列顺序由模型上的注解定义。
     *
     * @param name 工作表名称，不能为空
     * @param type 行模型类型，不能为空
     * @param <T> 行模型类型
     * @return 该工作表的写入器，生命周期随本写入入口
     * @throws XExcelException 工作表名称非法或行模型定义非法
     */
    <T> XSheetWriter<T> sheet(String name, Class<T> type);
}
