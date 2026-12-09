package com.wolaitou.order.service;

import com.alipay.api.AlipayApiException;
import com.alipay.api.AlipayClient;
import com.alipay.api.domain.AlipayTradePrecreateModel;
import com.alipay.api.domain.AlipayTradeQueryModel;
import com.alipay.api.internal.util.AlipaySignature;
import com.alipay.api.request.AlipayTradePrecreateRequest;
import com.alipay.api.request.AlipayTradeQueryRequest;
import com.alipay.api.response.AlipayTradePrecreateResponse;
import com.alipay.api.response.AlipayTradeQueryResponse;
import com.wolaitou.common.exception.BusinessException;
import com.wolaitou.order.config.AlipayProperties;
import com.wolaitou.order.domain.Payment;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.RoundingMode;
import java.util.Map;

/**
 * 支付宝当面付（扫码支付）网关适配。
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "wlt.payment.alipay", name = "enabled", havingValue = "true")
public class AlipayPaymentGateway {

    private static final String PAYMENT_TTL = "15m";

    private final AlipayClient alipayClient;
    private final AlipayProperties properties;

    public AlipayPaymentGateway(AlipayClient alipayClient, AlipayProperties properties) {
        this.alipayClient = alipayClient;
        this.properties = properties;
    }

    public QrPayResult precreate(Payment payment, String subjectSuffix) {
        AlipayTradePrecreateRequest request = new AlipayTradePrecreateRequest();
        request.setNotifyUrl(properties.getNotifyUrl());

        AlipayTradePrecreateModel model = new AlipayTradePrecreateModel();
        model.setOutTradeNo(payment.getPaymentNo());
        model.setTotalAmount(payment.getAmount().setScale(2, RoundingMode.HALF_UP).toPlainString());
        model.setSubject(truncate(properties.getSubjectPrefix() + " · " + subjectSuffix, 120));
        model.setTimeoutExpress(PAYMENT_TTL);
        request.setBizModel(model);

        try {
            AlipayTradePrecreateResponse response = alipayClient.execute(request);
            log.info("支付宝预下单 outTradeNo={} code={} msg={} qrCode={}",
                    payment.getPaymentNo(), response.getCode(), response.getMsg(),
                    StringUtils.hasText(response.getQrCode()) ? "YES" : "NO");
            if (!response.isSuccess() || !StringUtils.hasText(response.getQrCode())) {
                String message = StringUtils.hasText(response.getSubMsg())
                        ? response.getSubMsg() : response.getMsg();
                throw new BusinessException(502, "支付宝预下单失败：" + message);
            }
            return new QrPayResult(response.getQrCode(), response.getBody());
        } catch (AlipayApiException ex) {
            log.error("支付宝预下单异常 outTradeNo={}", payment.getPaymentNo(), ex);
            throw new BusinessException(502, "支付宝预下单异常，请稍后重试");
        }
    }

    public TradeQueryResult query(String outTradeNo) {
        AlipayTradeQueryRequest request = new AlipayTradeQueryRequest();
        AlipayTradeQueryModel model = new AlipayTradeQueryModel();
        model.setOutTradeNo(outTradeNo);
        request.setBizModel(model);

        try {
            AlipayTradeQueryResponse response = alipayClient.execute(request);
            if (!response.isSuccess()) {
                log.info("支付宝查单未支付 outTradeNo={} code={} subMsg={}",
                        outTradeNo, response.getSubCode(), response.getSubMsg());
                return TradeQueryResult.notFound();
            }
            return new TradeQueryResult(
                    response.getTradeStatus(),
                    response.getTradeNo(),
                    response.getBuyerUserId(),
                    response.getTotalAmount()
            );
        } catch (AlipayApiException ex) {
            log.warn("支付宝查单异常 outTradeNo={}: {}", outTradeNo, ex.getMessage());
            return TradeQueryResult.notFound();
        }
    }

    public boolean verifyNotify(Map<String, String> params) {
        try {
            return AlipaySignature.rsaCheckV1(
                    params,
                    properties.resolvedAlipayPublicKey(),
                    properties.getCharset(),
                    properties.getSignType()
            );
        } catch (AlipayApiException ex) {
            log.warn("支付宝异步通知验签异常: {}", ex.getMessage());
            return false;
        }
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    public record QrPayResult(String qrCode, String rawResponse) {
    }

    public record TradeQueryResult(String tradeStatus, String tradeNo, String buyerId, String totalAmount) {

        public static TradeQueryResult notFound() {
            return new TradeQueryResult(null, null, null, null);
        }

        public boolean paid() {
            return "TRADE_SUCCESS".equals(tradeStatus) || "TRADE_FINISHED".equals(tradeStatus);
        }
    }
}
