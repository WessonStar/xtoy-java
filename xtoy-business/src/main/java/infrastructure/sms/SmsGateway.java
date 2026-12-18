package infrastructure.sms;

import infrastructure.base.IdentifiedGateway;
import infrastructure.sms.model.SmsSendRecord;
import infrastructure.sms.model.SmsSendRecordQuery;
import infrastructure.sms.model.SmsSendResult;
import infrastructure.sms.model.TemplateSmsSendCmd;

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
