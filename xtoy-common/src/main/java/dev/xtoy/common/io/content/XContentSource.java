package dev.xtoy.common.io.content;

import java.io.IOException;

/**
 * 从指定位置打开内容。
 *
 * @param <L> 内容位置的类型
 */
public interface XContentSource<L> {
    /**
     * @param location 内容位置
     * @return 内容流、字节长度和 MIME 类型，由调用方关闭
     * @throws IOException 无法打开或读取来源
     */
    XOpenedContent open(L location) throws IOException;
}
