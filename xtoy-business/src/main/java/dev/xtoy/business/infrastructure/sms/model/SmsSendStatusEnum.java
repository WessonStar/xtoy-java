package dev.xtoy.business.infrastructure.sms.model;

import dev.xtoy.common.enums.XIdMember;
import lombok.Getter;

/**
 * 短信发送状态
 */
public enum SmsSendStatusEnum implements XIdMember {
    PENDING_RECEIPT(1, "等待回执"),
    FAILED(2, "发送失败"),
    DELIVERED(3, "发送成功");

    private final int id;
    @Getter
    private final String label;

    SmsSendStatusEnum(int id, String label) {
        this.id = id;
        this.label = label;
    }

    @Override
    public int getId() {
        return id;
    }
}
