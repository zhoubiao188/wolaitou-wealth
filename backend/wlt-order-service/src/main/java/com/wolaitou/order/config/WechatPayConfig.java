package com.wolaitou.order.config;

import com.wechat.pay.java.core.RSAAutoCertificateConfig;
import com.wechat.pay.java.core.http.AbstractHttpClient;
import com.wechat.pay.java.core.http.DefaultHttpClientBuilder;
import com.wechat.pay.java.core.notification.NotificationParser;
import com.wechat.pay.java.service.payments.nativepay.NativePayService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 微信支付 v3 SDK 配置。仅在启用 Native 充值或商家转账时初始化。
 */
@Configuration
@EnableConfigurationProperties(WechatPayProperties.class)
public class WechatPayConfig {

    @Bean
    @ConditionalOnExpression("${wlt.payment.wechat.enabled:false} || ${wlt.payment.wechat.transfer-enabled:false}")
    public RSAAutoCertificateConfig wechatPaySdkConfig(WechatPayProperties properties) {
        properties.validate();
        return new RSAAutoCertificateConfig.Builder()
                .merchantId(properties.getMchId())
                .privateKey(properties.resolvedPrivateKey())
                .merchantSerialNumber(properties.getMerchantSerialNumber())
                .apiV3Key(properties.getApiV3Key())
                .build();
    }

    @Bean
    @ConditionalOnProperty(prefix = "wlt.payment.wechat", name = "enabled", havingValue = "true")
    public NativePayService wechatNativePayService(RSAAutoCertificateConfig config) {
        return new NativePayService.Builder().config(config).build();
    }

    /**
     * 商家转账新接口没有对应的 SDK Service，使用通用 HttpClient 发起签名请求。
     */
    @Bean
    @ConditionalOnProperty(prefix = "wlt.payment.wechat", name = "transfer-enabled", havingValue = "true")
    public AbstractHttpClient wechatPayHttpClient(WechatPayProperties properties,
                                                  RSAAutoCertificateConfig config) {
        return new DefaultHttpClientBuilder()
                .config(config)
                .connectTimeoutMs(properties.getConnectTimeoutMs())
                .readTimeoutMs(properties.getReadTimeoutMs())
                .writeTimeoutMs(properties.getReadTimeoutMs())
                .build();
    }

    @Bean
    @ConditionalOnExpression("${wlt.payment.wechat.enabled:false} || ${wlt.payment.wechat.transfer-enabled:false}")
    public NotificationParser wechatNotificationParser(RSAAutoCertificateConfig config) {
        return new NotificationParser(config);
    }
}
