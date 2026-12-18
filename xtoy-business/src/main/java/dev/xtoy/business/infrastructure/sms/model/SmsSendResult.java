package dev.xtoy.business.infrastructure.sms.model;

import lombok.Data;

@Data
public class SmsSendResult {
    /**
     * 供应商已受理
     */
    private boolean accepted;

    /**
     * 消息 ID
     */
    private String messageId;
}
