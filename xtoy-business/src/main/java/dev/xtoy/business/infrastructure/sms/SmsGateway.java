package dev.xtoy.business.infrastructure.sms;

import dev.xtoy.business.infrastructure.base.IdentifiedGateway;
import dev.xtoy.business.infrastructure.sms.model.SmsSendRecord;
import dev.xtoy.business.infrastructure.sms.model.SmsSendRecordQuery;
import dev.xtoy.business.infrastructure.sms.model.SmsSendResult;
import dev.xtoy.business.infrastructure.sms.model.TemplateSmsSendCmd;

import java.util.List;

/**
 * 短信网关
 */
public interface SmsGateway extends IdentifiedGateway {
    /**
     * 发送模板短信
     * @param cmd 模板命令
     * @return 发送结果
     */
    SmsSendResult sendTemplateSms(TemplateSmsSendCmd cmd);

    /**
     * 查询发送记录
     * @param query 查询条件
     * @return 发送记录
     */
    List<SmsSendRecord> querySendRecord(SmsSendRecordQuery query);
}
