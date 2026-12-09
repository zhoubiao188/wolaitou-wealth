package com.wolaitou.auth.service;

import com.aliyun.dysmsapi20170525.Client;
import com.aliyun.dysmsapi20170525.models.SendSmsRequest;
import com.aliyun.dysmsapi20170525.models.SendSmsResponse;
import com.aliyun.teaopenapi.models.Config;
import com.wolaitou.auth.config.AliyunSmsProperties;
import com.wolaitou.common.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class AliyunSmsSender implements SmsSender {

    private final AliyunSmsProperties properties;
    private final Client client;

    public AliyunSmsSender(AliyunSmsProperties properties) {
        this.properties = properties;
        try {
            Config config = new Config()
                    .setAccessKeyId(properties.getAccessKeyId())
                    .setAccessKeySecret(properties.getAccessKeySecret())
                    .setRegionId(properties.getRegionId())
                    .setEndpoint(properties.getEndpoint());
            this.client = new Client(config);
        } catch (Exception ex) {
            throw new IllegalStateException("初始化阿里云短信客户端失败", ex);
        }
    }

    @Override
    public void send(String phone, String code) {
        SendSmsRequest request = new SendSmsRequest()
                .setPhoneNumbers(phone)
                .setSignName(properties.getSignName())
                .setTemplateCode(properties.getTemplateCode())
                .setTemplateParam("{\"code\":\"" + code + "\"}");
        try {
            SendSmsResponse response = client.sendSms(request);
            String resultCode = response.getBody() == null ? null : response.getBody().getCode();
            if (!"OK".equals(resultCode)) {
                String message = response.getBody() == null ? "无响应" : response.getBody().getMessage();
                log.error("阿里云短信发送失败 phone={} code={} message={}", phone, resultCode, message);
                throw new BusinessException(502, "短信发送失败，请稍后重试");
            }
            log.info("阿里云短信发送成功 phone={} requestId={}", phone,
                    response.getBody().getRequestId());
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("阿里云短信发送异常 phone={}", phone, ex);
            throw new BusinessException(502, "短信发送异常，请稍后重试");
        }
    }

    @Override
    public boolean mock() {
        return false;
    }
}
