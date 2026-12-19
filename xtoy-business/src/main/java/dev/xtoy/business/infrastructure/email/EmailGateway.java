package dev.xtoy.business.infrastructure.email;

import dev.xtoy.business.infrastructure.base.IdentifiedGateway;
import dev.xtoy.business.infrastructure.email.exception.EmailProviderException;
import dev.xtoy.business.infrastructure.email.model.EmailSendCmd;

/**
 * 邮件网关
 */
public interface EmailGateway extends IdentifiedGateway {
    /**
     * 同步提交一封邮件。正常返回表示邮件服务已接受向所有指定收件人发送，最终投递状态由邮件服务决定。
     *
     * @param cmd 邮件发送命令，附件流由调用方关闭
     * @throws EmailProviderException 提交失败、部分收件人被拒绝或无法确认受理结果
     */
    void send(EmailSendCmd cmd);
}
