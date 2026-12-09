package com.wolaitou.order.controller;

import com.wolaitou.order.service.PaymentService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 支付宝异步通知入口。该路径在网关与 order-service 中都配置为匿名访问，
 * 安全性依赖 AlipaySignature RSA2 验签、appId 与金额校验。
 */
@Slf4j
@RestController
@RequestMapping("/api/payments")
public class AlipayNotifyController {

    private final PaymentService paymentService;

    public AlipayNotifyController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping(
            value = "/alipay/notify",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
            produces = MediaType.TEXT_PLAIN_VALUE
    )
    public String notify(HttpServletRequest request) {
        Map<String, String> params = new LinkedHashMap<>();
        request.getParameterMap().forEach((key, values) ->
                params.put(key, values == null || values.length == 0 ? "" : values[0]));
        log.info("收到支付宝异步通知 outTradeNo={} tradeStatus={}",
                params.get("out_trade_no"), params.get("trade_status"));
        try {
            return paymentService.handleAlipayNotify(params);
        } catch (Exception ex) {
            log.error("处理支付宝异步通知异常", ex);
            return "failure";
        }
    }
}
