package com.wolaitou.order.domain;

import com.wolaitou.common.jpa.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "payments")
public class Payment extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "payment_no", nullable = false, unique = true, length = 32)
    private String paymentNo;

    @Column(name = "order_no", nullable = false, length = 32)
    private String orderNo;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 32)
    private String channel;

    /**
     * PRODUCT_ORDER / RECHARGE
     */
    @Column(name = "biz_type", nullable = false, length = 32)
    private String bizType = "PRODUCT_ORDER";

    /**
     * MOCK / ALIPAY / ALIPAY_SANDBOX
     */
    @Column(length = 32)
    private String provider;

    @Column(name = "qr_code", length = 512)
    private String qrCode;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private PaymentStatus status = PaymentStatus.PENDING;

    @Column(name = "platform_trade_no", length = 64)
    private String platformTradeNo;

    @Column(name = "buyer_id", length = 64)
    private String buyerId;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;
}
