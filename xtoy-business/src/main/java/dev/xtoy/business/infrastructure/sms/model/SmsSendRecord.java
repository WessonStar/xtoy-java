package dev.xtoy.business.infrastructure.sms.model;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class SmsSendRecord {
    /**
     * 手机号
     */
    private String phoneNumber;

    /**
     * 消息 ID
     */
    private String messageId;

    /**
     * 发送时间
     */
    private Instant sendTime;

    /**
     * 接收时间
     */
    private Instant receiveTime;

    /**
     * 内容
     */
    private String content;

    /**
     * 发送状态
     */
    private SmsSendStatusEnum sendStatus;

    /**
     * 状态码
     */
    private String statusCode;
}
