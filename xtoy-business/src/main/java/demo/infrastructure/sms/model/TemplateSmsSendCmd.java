package demo.infrastructure.sms.model;

import lombok.Data;

import java.util.Map;

@Data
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
