package demo.sms.model;

import lombok.Data;

@Data
public class SmsSendResult {
    /**
     * 供应商已受理
     */
    private boolean accepted;

    /**
     * 发送回执 ID，用于查询投递状态
     */
    private String bizId;
}
