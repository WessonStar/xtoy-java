package dev.xtoy.business.infrastructure.oss;

import java.net.URI;
import java.util.Optional;

/**
 * 在对象键和访问 URL 之间转换。每个实例对应一个存储桶及其访问域名和路径规则。
 * 转换无需访问存储服务，解析成功仅表示 URL 符合当前实例的配置。
 */
public interface ObjectStorageUrlResolver {
    /**
     * 根据对象键生成绝对访问 URL。
     *
     * @param key 非空的原始对象键，由实现按 URL 路径规则编码
     * @return 对象的访问 URL。将该 URL 传给 {@link #resolveKey(URI)} 可得到原始对象键
     */
    URI resolveUrl(String key);

    /**
     * 校验 URL 的协议、主机、端口和路径范围，再解码对象键。
     *
     * @param url 待解析的绝对 URL
     * @return 解码后的原始对象键。URL 不属于当前配置或无法解析出对象键时返回空值
     */
    Optional<String> resolveKey(URI url);
}
