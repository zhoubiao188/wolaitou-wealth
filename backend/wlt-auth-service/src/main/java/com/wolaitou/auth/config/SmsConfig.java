package com.wolaitou.auth.config;

import com.wolaitou.auth.service.AliyunSmsSender;
import com.wolaitou.auth.service.MockSmsSender;
import com.wolaitou.auth.service.SmsSender;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(AliyunSmsProperties.class)
public class SmsConfig {

    @Bean
    public SmsSender smsSender(AliyunSmsProperties properties) {
        if (properties.isEnabled()) {
            properties.validate();
            return new AliyunSmsSender(properties);
        }
        return new MockSmsSender();
    }
}
