package dev.xtoy.business.infrastructure.oss;

import dev.xtoy.business.infrastructure.base.IdentifiedGateway;
import dev.xtoy.business.infrastructure.oss.exception.TemporaryCredentialProviderException;
import dev.xtoy.business.infrastructure.oss.model.ObjectStorageCredentialRequest;
import dev.xtoy.business.infrastructure.oss.model.TemporaryCredentials;

/**
 * 向云供应商申请用于访问对象存储的临时凭证。
 */
public interface ObjectStorageCredentialGateway extends IdentifiedGateway {
    /**
     * 为业务服务已授权的存储桶和对象范围申请临时凭证。
     * 实现应将每条授权的操作限制在该条授权指定的对象范围内。
     * 供应商无法表达所请求的权限范围时，应拒绝签发。
     *
     * @param request 已授权的存储桶、对象权限和请求有效期
     * @return 临时凭证及供应商实际返回的过期时间
     * @throws TemporaryCredentialProviderException 供应商调用失败或无法按请求范围签发凭证
     */
    TemporaryCredentials issueTemporaryCredentials(ObjectStorageCredentialRequest request);
}
