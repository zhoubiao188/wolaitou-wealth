package com.wolaitou.order.controller;

import com.wolaitou.order.service.PaymentService;
import com.wolaitou.order.service.WechatPayGateway;
import com.wolaitou.order.service.WithdrawalTransferService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 微信支付 v3 回调。网关与服务端均匿名放行，安全依赖微信签名和 AES-GCM 解密。
 */
@RestController
@RequestMapping("/api/payments/wechat")
public class WechatPayNotifyController {

    private static final Logger log = LoggerFactory.getLogger(WechatPayNotifyController.class);
    private static final String DEFAULT_SIGN_TYPE = "WECHATPAY2-SHA256-RSA2048";

    private final WechatPayGateway wechatPayGateway;
    private final PaymentService paymentService;
    private final WithdrawalTransferService withdrawalTransferService;

    public WechatPayNotifyController(WechatPayGateway wechatPayGateway,
                                     PaymentService paymentService,
                                     WithdrawalTransferService withdrawalTransferService) {
        this.wechatPayGateway = wechatPayGateway;
        this.paymentService = paymentService;
        this.withdrawalTransferService = withdrawalTransferService;
    }

    @PostMapping("/notify")
    public ResponseEntity<Map<String, String>> notify(
            @RequestHeader(value = "Wechatpay-Serial", required = false) String serial,
            @RequestHeader(value = "Wechatpay-Nonce", required = false) String nonce,
            @RequestHeader(value = "Wechatpay-Signature", required = false) String signature,
            @RequestHeader(value = "Wechatpay-Signature-Type", required = false) String signType,
            @RequestHeader(value = "Wechatpay-Timestamp", required = false) String timestamp,
            @RequestBody String body) {
        try {
            requireHeaders(serial, nonce, signature, timestamp);
            WechatPayGateway.TransactionNotify notification = wechatPayGateway.parseNotification(
                    body, serial, nonce, signature,
                    StringUtils.hasText(signType) ? signType : DEFAULT_SIGN_TYPE,
                    timestamp,
                    WechatPayGateway.TransactionNotify.class
            );
            String result = paymentService.handleWechatNotify(notification);
            if ("SUCCESS".equals(result)) {
                return ok();
            }
            return fail("支付通知处理失败");
        } catch (Exception ex) {
            log.error("微信支付回调处理失败: {}", ex.getMessage(), ex);
            return fail("验签或处理失败");
        }
    }

    @PostMapping("/transfer-notify")
    public ResponseEntity<Map<String, String>> transferNotify(
            @RequestHeader(value = "Wechatpay-Serial", required = false) String serial,
            @RequestHeader(value = "Wechatpay-Nonce", required = false) String nonce,
            @RequestHeader(value = "Wechatpay-Signature", required = false) String signature,
            @RequestHeader(value = "Wechatpay-Signature-Type", required = false) String signType,
            @RequestHeader(value = "Wechatpay-Timestamp", required = false) String timestamp,
            @RequestBody String body) {
        try {
            requireHeaders(serial, nonce, signature, timestamp);
            WechatPayGateway.TransferNotify notification = wechatPayGateway.parseNotification(
                    body, serial, nonce, signature,
                    StringUtils.hasText(signType) ? signType : DEFAULT_SIGN_TYPE,
                    timestamp,
                    WechatPayGateway.TransferNotify.class
            );
            withdrawalTransferService.handleWechatNotify(notification);
            return ok();
        } catch (Exception ex) {
            log.error("微信转账回调处理失败: {}", ex.getMessage(), ex);
            return fail("验签或处理失败");
        }
    }

    private void requireHeaders(String serial, String nonce, String signature, String timestamp) {
        if (!StringUtils.hasText(serial)
                || !StringUtils.hasText(nonce)
                || !StringUtils.hasText(signature)
                || !StringUtils.hasText(timestamp)) {
            throw new IllegalArgumentException("缺少微信支付签名头");
        }
    }

    private ResponseEntity<Map<String, String>> ok() {
        return ResponseEntity.ok(Map.of("code", "SUCCESS", "message", "成功"));
    }

    private ResponseEntity<Map<String, String>> fail(String message) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("code", "FAIL", "message", message));
    }
}
