package com.wolaitou.order.service;

import com.wolaitou.common.api.ApiResponse;
import com.wolaitou.common.exception.BusinessException;
import com.wolaitou.order.client.ProductClient;
import com.wolaitou.order.client.UserWalletClient;
import com.wolaitou.order.config.AlipayProperties;
import com.wolaitou.order.config.WechatPayProperties;
import com.wolaitou.order.domain.Order;
import com.wolaitou.order.domain.OrderStatus;
import com.wolaitou.order.domain.Payment;
import com.wolaitou.order.domain.PaymentStatus;
import com.wolaitou.order.domain.Recharge;
import com.wolaitou.order.domain.RechargeStatus;
import com.wolaitou.order.dto.PaymentView;
import com.wolaitou.order.dto.WalletCreditRequest;
import com.wolaitou.order.dto.WalletCreditResult;
import com.wolaitou.order.repository.OrderRepository;
import com.wolaitou.order.repository.PaymentRepository;
import com.wolaitou.order.repository.RechargeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
@Transactional(readOnly = true)
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    private static final int PAYMENT_TTL_MINUTES = 15;

    public static final String BIZ_PRODUCT_ORDER = "PRODUCT_ORDER";
    public static final String BIZ_RECHARGE = "RECHARGE";

    private static final String PROVIDER_MOCK = "MOCK";
    private static final String PROVIDER_ALIPAY = "ALIPAY";
    private static final String PROVIDER_ALIPAY_SANDBOX = "ALIPAY_SANDBOX";
    private static final String PROVIDER_WECHAT = "WECHAT";

    private static final String CHANNEL_ALIPAY = "ALIPAY";
    private static final String CHANNEL_WECHAT = "WECHAT";

    private final OrderRepository orderRepository;
    private final RechargeRepository rechargeRepository;
    private final PaymentRepository paymentRepository;
    private final ProductClient productClient;
    private final UserWalletClient userWalletClient;
    private final AlipayProperties alipayProperties;
    private final WechatPayProperties wechatPayProperties;
    private final ObjectProvider<AlipayPaymentGateway> alipayGatewayProvider;
    private final ObjectProvider<WechatPayGateway> wechatGatewayProvider;

    public PaymentService(OrderRepository orderRepository,
                          RechargeRepository rechargeRepository,
                          PaymentRepository paymentRepository,
                          ProductClient productClient,
                          UserWalletClient userWalletClient,
                          AlipayProperties alipayProperties,
                          WechatPayProperties wechatPayProperties,
                          ObjectProvider<AlipayPaymentGateway> alipayGatewayProvider,
                          ObjectProvider<WechatPayGateway> wechatGatewayProvider) {
        this.orderRepository = orderRepository;
        this.rechargeRepository = rechargeRepository;
        this.paymentRepository = paymentRepository;
        this.productClient = productClient;
        this.userWalletClient = userWalletClient;
        this.alipayProperties = alipayProperties;
        this.wechatPayProperties = wechatPayProperties;
        this.alipayGatewayProvider = alipayGatewayProvider;
        this.wechatGatewayProvider = wechatGatewayProvider;
    }

    @Transactional
    public PaymentView createPayment(Long userId, String orderNo) {
        Order order = orderRepository.findByOrderNoAndUserId(orderNo, userId)
                .orElseThrow(() -> BusinessException.notFound("订单不存在"));

        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            return paymentRepository.findFirstByOrderNoAndBizTypeAndStatusOrderByCreatedAtDesc(
                            orderNo, BIZ_PRODUCT_ORDER, PaymentStatus.SUCCESS)
                    .map(payment -> toView(payment, order.getStatus().name()))
                    .orElseThrow(() -> BusinessException.conflict("当前订单状态不可支付"));
        }
        return createPendingPayment(userId, BIZ_PRODUCT_ORDER, orderNo, order.getAmount(),
                order.getProductName(), order.getStatus().name(), CHANNEL_ALIPAY);
    }

    /**
     * 余额充值支付。充值单与支付单通过 bizType=RECHARGE + rechargeNo 关联。
     */
    @Transactional
    public PaymentView createRechargePayment(Long userId, Recharge recharge) {
        if (recharge.getStatus() != RechargeStatus.PENDING) {
            throw BusinessException.conflict("充值单状态不允许支付");
        }
        return createPendingPayment(userId, BIZ_RECHARGE, recharge.getRechargeNo(), recharge.getAmount(),
                "账户充值", recharge.getStatus().name(), recharge.getChannel());
    }

    public PaymentView getPayment(Long userId, String paymentNo) {
        Payment payment = paymentRepository.findByPaymentNoAndUserId(paymentNo, userId)
                .orElseThrow(() -> BusinessException.notFound("支付单不存在"));
        return toView(payment, resolveBizStatus(payment));
    }

    /**
     * 主动查单：本地开发时异步通知无法访问 localhost，前端通过此接口轮询支付结果。
     */
    @Transactional
    public PaymentView syncPayment(Long userId, String paymentNo) {
        Payment payment = paymentRepository.findByPaymentNoAndUserId(paymentNo, userId)
                .orElseThrow(() -> BusinessException.notFound("支付单不存在"));

        if (payment.getStatus() != PaymentStatus.PENDING) {
            return toView(payment, resolveBizStatus(payment));
        }
        if (PROVIDER_WECHAT.equals(payment.getProvider())) {
            if (!wechatPayProperties.isEnabled()) {
                return toView(payment, resolveBizStatus(payment));
            }
            WechatPayGateway.TradeQueryResult result = requireWechatGateway().query(paymentNo);
            if (result.paid()) {
                markPaid(payment, result.tradeNo(), result.buyerId());
            }
            return toView(payment, resolveBizStatus(payment));
        }
        if (!isAlipayProvider(payment.getProvider()) || !alipayProperties.isEnabled()) {
            return toView(payment, resolveBizStatus(payment));
        }

        AlipayPaymentGateway gateway = requireAlipayGateway();
        AlipayPaymentGateway.TradeQueryResult result = gateway.query(paymentNo);
        if (result.paid()) {
            markPaid(payment, result.tradeNo(), result.buyerId());
        }
        return toView(payment, resolveBizStatus(payment));
    }

    /**
     * 演示环境的模拟支付成功回调。只允许 MOCK 支付单，真实通道单一律拒绝。
     */
    @Transactional
    public PaymentView mockConfirm(Long userId, String paymentNo) {
        Payment payment = paymentRepository.findByPaymentNoAndUserId(paymentNo, userId)
                .orElseThrow(() -> BusinessException.notFound("支付单不存在"));

        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            return toView(payment, resolveBizStatus(payment));
        }
        if (!PROVIDER_MOCK.equals(payment.getProvider())) {
            throw BusinessException.forbidden("当前支付单使用真实支付通道，模拟支付已禁用");
        }
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw BusinessException.conflict("支付单已失效，请重新发起支付");
        }
        if (isExpired(payment)) {
            payment.setStatus(PaymentStatus.EXPIRED);
            paymentRepository.save(payment);
            throw BusinessException.conflict("支付单已过期，请重新发起支付");
        }

        String mockTradeNo = "MOCK" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
        markPaid(payment, mockTradeNo, null);
        return toView(payment, resolveBizStatus(payment));
    }

    /**
     * 支付宝异步通知。返回字符串 success / failure 给支付宝。
     */
    @Transactional
    public String handleAlipayNotify(Map<String, String> params) {
        if (!alipayProperties.isEnabled()) {
            log.warn("收到支付宝异步通知，但当前未启用支付宝支付");
            return "failure";
        }
        AlipayPaymentGateway gateway = requireAlipayGateway();
        if (!gateway.verifyNotify(params)) {
            log.warn("支付宝异步通知验签失败 outTradeNo={}", params.get("out_trade_no"));
            return "failure";
        }
        if (!alipayProperties.getAppId().equals(params.get("app_id"))) {
            log.error("支付宝异步通知 appId 不匹配 expected={} actual={}",
                    alipayProperties.getAppId(), params.get("app_id"));
            return "failure";
        }

        String paymentNo = params.get("out_trade_no");
        String tradeStatus = params.get("trade_status");
        if (!"TRADE_SUCCESS".equals(tradeStatus) && !"TRADE_FINISHED".equals(tradeStatus)) {
            log.info("支付宝通知非成功状态 outTradeNo={} status={}", paymentNo, tradeStatus);
            return "success";
        }

        Payment payment = paymentRepository.findByPaymentNo(paymentNo).orElse(null);
        if (payment == null) {
            log.warn("支付宝通知对应的支付单不存在 outTradeNo={}", paymentNo);
            return "failure";
        }
        if (!isAlipayProvider(payment.getProvider())) {
            log.error("支付单不是支付宝通道，拒绝异步通知 outTradeNo={} provider={}",
                    paymentNo, payment.getProvider());
            return "failure";
        }
        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            return "success";
        }

        BigDecimal notifyAmount;
        try {
            notifyAmount = new BigDecimal(params.getOrDefault("total_amount", "0"));
        } catch (NumberFormatException ex) {
            log.error("支付宝通知金额格式错误 outTradeNo={} totalAmount={}",
                    paymentNo, params.get("total_amount"));
            return "failure";
        }
        if (payment.getAmount().compareTo(notifyAmount) != 0) {
            log.error("支付宝通知金额不匹配 outTradeNo={} expected={} actual={}",
                    paymentNo, payment.getAmount(), notifyAmount);
            return "failure";
        }

        markPaid(payment, params.get("trade_no"), params.get("buyer_id"));
        log.info("支付宝异步通知处理成功 outTradeNo={} tradeNo={} bizType={}",
                paymentNo, params.get("trade_no"), payment.getBizType());
        return "success";
    }

    /**
     * 微信支付 Native 异步通知。返回 SUCCESS / FAIL 给微信。
     */
    @Transactional
    public String handleWechatNotify(WechatPayGateway.TransactionNotify notify) {
        if (!wechatPayProperties.isEnabled()) {
            log.warn("收到微信支付通知，但当前未启用微信支付");
            return "FAIL";
        }
        if (notify == null
                || !wechatPayProperties.getAppId().equals(notify.getAppid())
                || !wechatPayProperties.getMchId().equals(notify.getMchid())) {
            log.error("微信支付通知 appid/mchid 不匹配");
            return "FAIL";
        }
        if (!"SUCCESS".equals(notify.getTradeState())) {
            log.info("微信支付通知非成功状态 outTradeNo={} state={}",
                    notify.getOutTradeNo(), notify.getTradeState());
            return "SUCCESS";
        }
        Payment payment = paymentRepository.findByPaymentNo(notify.getOutTradeNo()).orElse(null);
        if (payment == null) {
            log.warn("微信支付通知对应的支付单不存在 outTradeNo={}", notify.getOutTradeNo());
            return "FAIL";
        }
        if (!PROVIDER_WECHAT.equals(payment.getProvider())) {
            log.error("支付单不是微信通道，拒绝通知 outTradeNo={} provider={}",
                    notify.getOutTradeNo(), payment.getProvider());
            return "FAIL";
        }
        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            return "SUCCESS";
        }
        Integer notifyTotal = notify.getAmount() == null ? null : notify.getAmount().getTotal();
        if (notifyTotal == null) {
            log.error("微信支付通知缺少金额 outTradeNo={}", notify.getOutTradeNo());
            return "FAIL";
        }
        int expectedTotal;
        try {
            expectedTotal = payment.getAmount().movePointRight(2).intValueExact();
        } catch (ArithmeticException ex) {
            log.error("支付单金额精度异常 paymentNo={} amount={}", payment.getPaymentNo(), payment.getAmount());
            return "FAIL";
        }
        if (expectedTotal != notifyTotal) {
            log.error("微信支付通知金额不匹配 outTradeNo={} expected={} actual={}",
                    notify.getOutTradeNo(), expectedTotal, notifyTotal);
            return "FAIL";
        }
        String buyerId = notify.getPayer() == null ? null : notify.getPayer().getOpenid();
        markPaid(payment, notify.getTransactionId(), buyerId);
        log.info("微信支付通知处理成功 outTradeNo={} transactionId={}",
                notify.getOutTradeNo(), notify.getTransactionId());
        return "SUCCESS";
    }

    private PaymentView createPendingPayment(Long userId,
                                             String bizType,
                                             String bizNo,
                                             BigDecimal amount,
                                             String subjectSuffix,
                                             String bizStatus,
                                             String channel) {
        String normalizedChannel = normalizeChannel(channel);
        String desiredProvider = providerForChannel(normalizedChannel);

        Payment existing = paymentRepository
                .findFirstByOrderNoAndBizTypeAndStatusOrderByCreatedAtDesc(bizNo, bizType, PaymentStatus.PENDING)
                .orElse(null);
        if (existing != null) {
            boolean providerMismatch = !desiredProvider.equals(existing.getProvider());
            boolean missingQrCode = isRealProvider(desiredProvider) && !StringUtils.hasText(existing.getQrCode());
            if (!isExpired(existing) && !providerMismatch && !missingQrCode) {
                return toView(existing, bizStatus);
            }
            existing.setStatus(PaymentStatus.EXPIRED);
            paymentRepository.save(existing);
        }

        Payment payment = new Payment();
        payment.setPaymentNo(nextPaymentNo());
        payment.setOrderNo(bizNo);
        payment.setBizType(bizType);
        payment.setUserId(userId);
        payment.setChannel(normalizedChannel);
        payment.setProvider(desiredProvider);
        payment.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
        payment.setStatus(PaymentStatus.PENDING);
        Payment saved = paymentRepository.save(payment);

        if (CHANNEL_ALIPAY.equals(normalizedChannel) && alipayProperties.isEnabled()) {
            AlipayPaymentGateway gateway = requireAlipayGateway();
            AlipayPaymentGateway.QrPayResult result = gateway.precreate(saved, subjectSuffix);
            saved.setQrCode(result.qrCode());
            saved = paymentRepository.save(saved);
        } else if (CHANNEL_WECHAT.equals(normalizedChannel) && wechatPayProperties.isEnabled()) {
            WechatPayGateway gateway = requireWechatGateway();
            String subject = wechatPayProperties.getSubjectPrefix() + " · " + subjectSuffix;
            WechatPayGateway.QrPayResult result = gateway.precreate(
                    saved.getPaymentNo(),
                    saved.getAmount(),
                    subject,
                    BIZ_RECHARGE
            );
            saved.setQrCode(result.qrCode());
            saved = paymentRepository.save(saved);
        }
        return toView(saved, bizStatus);
    }

    private void markPaid(Payment payment, String tradeNo, String buyerId) {
        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();

        if (BIZ_RECHARGE.equals(payment.getBizType())) {
            Recharge recharge = rechargeRepository.findByRechargeNo(payment.getOrderNo())
                    .orElseThrow(() -> BusinessException.notFound("充值单不存在"));
            if (recharge.getStatus() != RechargeStatus.SUCCESS) {
                ApiResponse<WalletCreditResult> response = userWalletClient.credit(
                        payment.getUserId(),
                        new WalletCreditRequest(payment.getAmount(), payment.getPaymentNo(), "账户充值")
                );
                if (response == null || response.data() == null) {
                    throw new BusinessException(502, "余额入账失败，请稍后重试");
                }
                recharge.setStatus(RechargeStatus.SUCCESS);
                recharge.setPaymentNo(payment.getPaymentNo());
                rechargeRepository.save(recharge);
            }
        } else {
            Order order = orderRepository.findByOrderNo(payment.getOrderNo())
                    .orElseThrow(() -> BusinessException.notFound("订单不存在"));
            if (order.getStatus() != OrderStatus.PAID) {
                order.setStatus(OrderStatus.PAID);
                order.setPaidAt(now);
                order.setPaymentChannel(payment.getChannel());
                orderRepository.save(order);
                try {
                    productClient.incrementSales(order.getProductId());
                } catch (Exception ex) {
                    log.warn("更新产品销量失败 productId={}: {}", order.getProductId(), ex.getMessage());
                }
            }
        }

        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setPaidAt(now);
        if (StringUtils.hasText(tradeNo)) {
            payment.setPlatformTradeNo(tradeNo);
        }
        if (StringUtils.hasText(buyerId)) {
            payment.setBuyerId(buyerId);
        }
        paymentRepository.save(payment);
    }

    private String resolveBizStatus(Payment payment) {
        if (BIZ_RECHARGE.equals(payment.getBizType())) {
            return rechargeRepository.findByRechargeNo(payment.getOrderNo())
                    .map(recharge -> recharge.getStatus().name())
                    .orElse("UNKNOWN");
        }
        return orderRepository.findByOrderNo(payment.getOrderNo())
                .map(order -> order.getStatus().name())
                .orElse("UNKNOWN");
    }

    private AlipayPaymentGateway requireAlipayGateway() {
        AlipayPaymentGateway gateway = alipayGatewayProvider.getIfAvailable();
        if (gateway == null) {
            throw new BusinessException(503, "支付宝支付未启用或配置不完整");
        }
        return gateway;
    }

    private WechatPayGateway requireWechatGateway() {
        WechatPayGateway gateway = wechatGatewayProvider.getIfAvailable();
        if (gateway == null) {
            throw new BusinessException(503, "微信支付未启用或配置不完整");
        }
        return gateway;
    }

    private String providerForChannel(String channel) {
        if (CHANNEL_WECHAT.equals(channel)) {
            return wechatPayProperties.isEnabled() ? PROVIDER_WECHAT : PROVIDER_MOCK;
        }
        return currentAlipayProvider();
    }

    private String currentAlipayProvider() {
        if (!alipayProperties.isEnabled()) {
            return PROVIDER_MOCK;
        }
        String gatewayUrl = alipayProperties.getGatewayUrl();
        boolean sandbox = gatewayUrl != null
                && (gatewayUrl.contains("sandbox") || gatewayUrl.contains("alipaydev"));
        return sandbox ? PROVIDER_ALIPAY_SANDBOX : PROVIDER_ALIPAY;
    }

    private String normalizeChannel(String channel) {
        if (!StringUtils.hasText(channel)) {
            return CHANNEL_ALIPAY;
        }
        String value = channel.trim().toUpperCase(Locale.ROOT);
        if (!CHANNEL_ALIPAY.equals(value) && !CHANNEL_WECHAT.equals(value)) {
            throw BusinessException.badRequest("支付渠道仅支持支付宝或微信");
        }
        return value;
    }

    private boolean isRealProvider(String provider) {
        return PROVIDER_WECHAT.equals(provider) || isAlipayProvider(provider);
    }

    private boolean isAlipayProvider(String provider) {
        return PROVIDER_ALIPAY.equals(provider) || PROVIDER_ALIPAY_SANDBOX.equals(provider);
    }

    private boolean isExpired(Payment payment) {
        LocalDateTime createdAt = payment.getCreatedAt() == null ? LocalDateTime.now() : payment.getCreatedAt();
        return createdAt.plusMinutes(PAYMENT_TTL_MINUTES).isBefore(LocalDateTime.now());
    }

    private String nextPaymentNo() {
        String prefix = "PAY" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        for (int attempt = 0; attempt < 20; attempt++) {
            String paymentNo = prefix + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
            if (paymentRepository.findByPaymentNo(paymentNo).isEmpty()) {
                return paymentNo;
            }
        }
        throw new BusinessException(500, "生成支付单号失败，请重试");
    }

    private PaymentView toView(Payment payment, String bizStatus) {
        LocalDateTime createdAt = payment.getCreatedAt() == null ? LocalDateTime.now() : payment.getCreatedAt();
        String provider = StringUtils.hasText(payment.getProvider()) ? payment.getProvider() : PROVIDER_MOCK;
        String bizType = StringUtils.hasText(payment.getBizType()) ? payment.getBizType() : BIZ_PRODUCT_ORDER;
        String qrCode = payment.getQrCode();
        String qrPayload = StringUtils.hasText(qrCode)
                ? qrCode
                : "https://pay.wolaitou.local/checkout?paymentNo=" + payment.getPaymentNo()
                + "&amount=" + payment.getAmount();
        return new PaymentView(
                payment.getPaymentNo(),
                payment.getOrderNo(),
                payment.getAmount(),
                payment.getChannel(),
                payment.getStatus().name(),
                bizStatus,
                bizType,
                qrPayload,
                qrCode,
                provider,
                PROVIDER_ALIPAY_SANDBOX.equals(provider),
                createdAt.plusMinutes(PAYMENT_TTL_MINUTES),
                payment.getPaidAt()
        );
    }
}
