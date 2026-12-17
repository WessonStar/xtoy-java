package demo.sms.model;

import lombok.Data;

@Data
public class SmsSendDetailQuery {
    /**
     * 手机号
     */
    private String phoneNumber;

    /**
     * 发送回执 ID
     */
    private String bizId;

    /**
     * 发送日期: yyyyMMdd
     */
    private String sendDate;
}
