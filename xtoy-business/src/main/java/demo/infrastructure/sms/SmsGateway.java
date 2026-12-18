package demo.infrastructure.sms;

import demo.infrastructure.sms.model.SmsSendRecord;
import demo.infrastructure.sms.model.SmsSendRecordQuery;
import demo.infrastructure.sms.model.SmsSendResult;
import demo.infrastructure.sms.model.TemplateSmsSendCmd;

import java.util.List;

/**
 * 短信网关
 */
public interface SmsGateway {
    /**
     * 获取网关标识
     * @return 网关唯一标识
     */
    String getGatewayId();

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
