package com.wolaitou.order.config;

import com.alipay.api.AlipayClient;
import com.alipay.api.DefaultAlipayClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

@Slf4j
@Configuration
@EnableConfigurationProperties(AlipayProperties.class)
public class AlipayConfig {

    @Bean
    @ConditionalOnProperty(prefix = "wlt.payment.alipay", name = "enabled", havingValue = "true")
    public AlipayClient alipayClient(AlipayProperties properties) {
        properties.validate();
        log.info("支付宝支付已启用 appId={} gateway={} signType={}",
                properties.getAppId(), properties.getGatewayUrl(), properties.getSignType());
        if (!StringUtils.hasText(properties.getNotifyUrl())) {
            log.warn("未配置 ALIPAY_NOTIFY_URL，支付宝异步通知不可用；本地联调可使用主动查单同步");
        } else if (properties.getNotifyUrl().contains("localhost")
                || properties.getNotifyUrl().contains("127.0.0.1")) {
            log.warn("ALIPAY_NOTIFY_URL 指向本机地址，支付宝无法回调；本地测试请使用内网穿透，"
                    + "或依赖前端主动查单同步支付结果");
        }
        return new DefaultAlipayClient(
                properties.getGatewayUrl(),
                properties.getAppId(),
                properties.resolvedPrivateKey(),
                "json",
                properties.getCharset(),
                properties.resolvedAlipayPublicKey(),
                properties.getSignType()
        );
    }
}
