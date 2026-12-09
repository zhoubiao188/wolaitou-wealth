package com.wolaitou.auth.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

@Getter
@Setter
@ConfigurationProperties(prefix = "wlt.sms.aliyun")
public class AliyunSmsProperties {

    private boolean enabled = false;
    private String accessKeyId;
    private String accessKeySecret;
    private String signName;
    private String templateCode;
    private String regionId = "cn-hangzhou";
    private String endpoint = "dysmsapi.aliyuncs.com";

    public void validate() {
        if (!enabled) {
            return;
        }
        if (!StringUtils.hasText(accessKeyId) || !StringUtils.hasText(accessKeySecret)) {
            throw new IllegalStateException("阿里云短信已启用，但未配置 ALIYUN_ACCESS_KEY_ID / ALIYUN_ACCESS_KEY_SECRET");
        }
        if (!StringUtils.hasText(signName) || !StringUtils.hasText(templateCode)) {
            throw new IllegalStateException("阿里云短信已启用，但未配置 ALIYUN_SMS_SIGN_NAME / ALIYUN_SMS_TEMPLATE_CODE");
        }
    }
}
