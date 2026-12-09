package com.wolaitou.order.service;

import com.wolaitou.common.api.PageResponse;
import com.wolaitou.common.exception.BusinessException;
import com.wolaitou.order.domain.Recharge;
import com.wolaitou.order.domain.RechargeStatus;
import com.wolaitou.order.dto.PaymentView;
import com.wolaitou.order.dto.RechargeView;
import com.wolaitou.order.repository.RechargeRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

@Service
@Transactional(readOnly = true)
public class RechargeService {

    private static final BigDecimal MIN_AMOUNT = new BigDecimal("1.00");
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("50000.00");

    private final RechargeRepository rechargeRepository;
    private final PaymentService paymentService;

    public RechargeService(RechargeRepository rechargeRepository, PaymentService paymentService) {
        this.rechargeRepository = rechargeRepository;
        this.paymentService = paymentService;
    }

    /**
     * 创建余额充值单，并返回支付宝/微信（或模拟）支付单。
     */
    @Transactional
    public PaymentView create(Long userId, BigDecimal amount, String channel) {
        BigDecimal value = amount.setScale(2, RoundingMode.HALF_UP);
        if (value.compareTo(MIN_AMOUNT) < 0 || value.compareTo(MAX_AMOUNT) > 0) {
            throw BusinessException.badRequest("单次充值金额需在 1 - 50,000 元之间");
        }
        String normalizedChannel = StringUtils.hasText(channel)
                ? channel.trim().toUpperCase(Locale.ROOT)
                : "ALIPAY";
        if (!"ALIPAY".equals(normalizedChannel) && !"WECHAT".equals(normalizedChannel)) {
            throw BusinessException.badRequest("充值渠道仅支持支付宝或微信");
        }
        Recharge recharge = new Recharge();
        recharge.setRechargeNo(nextRechargeNo());
        recharge.setUserId(userId);
        recharge.setAmount(value);
        recharge.setChannel(normalizedChannel);
        recharge.setStatus(RechargeStatus.PENDING);
        recharge = rechargeRepository.save(recharge);

        PaymentView payment = paymentService.createRechargePayment(userId, recharge);
        recharge.setPaymentNo(payment.paymentNo());
        rechargeRepository.save(recharge);
        return payment;
    }

    public PageResponse<RechargeView> list(Long userId, int page, int size) {
        PageRequest pageRequest = PageRequest.of(Math.max(page, 1) - 1, Math.min(Math.max(size, 1), 50));
        return PageResponse.from(
                rechargeRepository.findByUserIdOrderByCreatedAtDesc(userId, pageRequest),
                recharge -> new RechargeView(
                        recharge.getRechargeNo(),
                        recharge.getAmount(),
                        recharge.getChannel(),
                        recharge.getStatus().name(),
                        recharge.getPaymentNo(),
                        recharge.getCreatedAt()
                )
        );
    }

    private String nextRechargeNo() {
        String prefix = "RC" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        for (int attempt = 0; attempt < 20; attempt++) {
            String rechargeNo = prefix + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
            if (!rechargeRepository.existsByRechargeNo(rechargeNo)) {
                return rechargeNo;
            }
        }
        throw new BusinessException(500, "生成充值单号失败，请重试");
    }
}
