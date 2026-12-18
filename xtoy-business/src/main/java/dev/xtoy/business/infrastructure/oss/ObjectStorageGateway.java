package dev.xtoy.business.infrastructure.oss;

import dev.xtoy.business.infrastructure.base.IdentifiedGateway;
import dev.xtoy.business.infrastructure.oss.exception.ObjectStorageProviderException;
import dev.xtoy.business.infrastructure.oss.model.ObjectMetadata;
import dev.xtoy.business.infrastructure.oss.model.PresignedRequest;
import dev.xtoy.business.infrastructure.oss.model.PutObjectRequest;
import dev.xtoy.business.infrastructure.oss.model.StoredObject;

import java.time.Duration;
import java.util.Optional;

/**
 * 对象存储网关。每个实例绑定一个由部署环境配置的存储桶，所有操作都在该桶内执行。
 * 对象键必须非空，并按原样传给供应商。
 * 方法同步执行，供应商调用失败时抛出 {@link ObjectStorageProviderException}。
 */
public interface ObjectStorageGateway extends IdentifiedGateway {
    /**
     * 上传对象。同一键已存在时覆盖当前对象。
     *
     * @param request 上传请求，内容流由调用方关闭
     */
    void putObject(PutObjectRequest request);

    /**
     * 打开对象内容流，并返回同一次下载的元数据。调用方负责关闭返回的对象。
     *
     * @return 对象明确不存在时返回空值。读取过程中发生的 I/O 错误由内容流报告
     */
    Optional<StoredObject> getObject(String key);

    /**
     * 查询对象元数据，无需下载内容。
     *
     * @return 对象明确不存在时返回空值
     */
    Optional<ObjectMetadata> headObject(String key);

    /**
     * 通过元数据查询判断对象是否存在，无需下载内容。
     *
     * @param key 对象键
     * @return 对象存在时返回 {@code true}，明确不存在时返回 {@code false}
     * @throws ObjectStorageProviderException 无法确认对象是否存在，例如权限不足或请求超时
     */
    default boolean objectExists(String key) {
        return headObject(key).isPresent();
    }

    /**
     * 删除当前对象。对象已经不存在时视为成功。
     */
    void deleteObject(String key);

    /**
     * 在当前存储桶内复制对象，保留内容类型和自定义元数据，覆盖已有目标。
     * 源对象不存在时抛出 {@link ObjectStorageProviderException}。
     */
    void copyObject(String sourceKey, String targetKey);

    /**
     * 生成临时 GET 请求。{@code validity} 必须为正数，并符合供应商允许的有效期。
     */
    default PresignedRequest presignGetObject(String key, Duration validity) {
        return presignGetObject(key, validity, null);
    }

    /**
     * 生成临时 GET 请求，可通过响应的 Content-Disposition 指定客户端下载时使用的文件名。
     * 实现应对文件名进行符合 RFC 6266 的编码，并在签名前设置响应头覆盖参数。
     *
     * @param key 源对象键
     * @param validity 请求有效期，必须为正数，并符合供应商允许的有效期
     * @param downloadFilename 下载文件名，对应 S3 GetObject 的 ResponseContentDisposition 中的文件名。
     *                         传 {@code null} 时使用供应商的默认响应行为
     * @throws IllegalArgumentException 文件名为空白，或含路径分隔符或控制字符
     */
    PresignedRequest presignGetObject(String key, Duration validity, String downloadFilename);

    /**
     * 生成临时 PUT 请求。{@code validity} 必须为正数，并符合供应商允许的有效期。
     * 使用该请求上传时，同一键已存在则覆盖当前对象。
     */
    PresignedRequest presignPutObject(String key, Duration validity);
}
