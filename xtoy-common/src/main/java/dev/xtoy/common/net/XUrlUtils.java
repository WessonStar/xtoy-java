package dev.xtoy.common.net;

import java.net.URI;
import java.net.URISyntaxException;

/**
 * URL 工具类
 */
public final class XUrlUtils {
    private XUrlUtils() {
    }

    /**
     * 移除 URI 引用的查询和片段，保留其余部分的原始拼写和百分号编码。
     * 对于不透明 URI，问号属于方案特定部分，会原样保留。
     *
     * @param url 绝对或相对 URI 引用
     * @return 移除查询和片段后的字符串；输入为 null、空白或 URI 语法无效时返回空字符串
     */
    public static String getBaseUrl(String url) {
        if (url == null || url.isBlank()) {
            return "";
        }

        try {
            URI uri = new URI(url);
            int end = url.length();
            String fragment = uri.getRawFragment();
            if (fragment != null) {
                end -= fragment.length() + 1;
            }
            String query = uri.getRawQuery();
            if (query != null) {
                end -= query.length() + 1;
            }
            return url.substring(0, end);
        } catch (URISyntaxException ex) {
            return "";
        }
    }
}
