package dev.xtoy.business.infrastructure.sms.model;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

@Data
@Builder
public class TemplateSmsSendCmd {
    /**
     * 手机号
     */
    private String phoneNumber;

    /**
     * 签名
     */
    private String signName;

    /**
     * 模板编号
     */
    private String templateCode;

    /**
     * 模板参数
     */
    private Map<String, String> templateParams;
}
