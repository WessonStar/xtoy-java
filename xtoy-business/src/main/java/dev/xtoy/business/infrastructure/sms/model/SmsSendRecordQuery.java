package dev.xtoy.business.infrastructure.sms.model;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class SmsSendRecordQuery {
    /**
     * 手机号
     */
    private String phoneNumber;

    /**
     * 查询起始时间，以短信发送时间为准
     */
    private Instant beginTime;

    /**
     * 查询截至时间，以短信发送时间为准
     */
    private Instant endTime;

    /**
     * 分页大小
     */
    private Integer pageSize;

    /**
     * 页码（从 1 开始）
     */
    private Integer pageIndex;
}
