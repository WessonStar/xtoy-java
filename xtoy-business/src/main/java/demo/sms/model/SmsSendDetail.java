package demo.sms.model;

import lombok.Data;

@Data
public class SmsSendDetail {
    /**
     * 手机号
     */
    private String phoneNumber;

    /**
     * 发送回执 ID
     */
    private String bizId;

    /**
     * 发送日期: yyyy-MM-dd HH:mm:ss
     */
    private String sendDate;

    /**
     * 接收日期: yyyy-MM-dd HH:mm:ss
     */
    private String receiveDate;

    /**
     * 内容
     */
    private String content;

    /**
     * 发送状态
     */
    private SmsSendStatusEnum sendStatus;

    /**
     * 错误码
     */
    private String errorCode;
}
