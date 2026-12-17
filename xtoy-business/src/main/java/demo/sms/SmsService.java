package demo.sms;

import demo.sms.model.SmsSendDetail;
import demo.sms.model.SmsSendDetailQuery;
import demo.sms.model.SmsSendResult;
import demo.sms.model.TemplateSmsSendCmd;

import java.util.Optional;

/**
 * 短信服务
 */
public interface SmsService {
    /**
     * 发送模板短信
     * @param cmd 模板命令
     * @return 发送结果
     */
    SmsSendResult sendTemplateSms(TemplateSmsSendCmd cmd);

    /**
     * 查询发送详情
     * @param query 查询条件
     * @return 发送详情
     */
    Optional<SmsSendDetail> querySendDetail(SmsSendDetailQuery query);
}
