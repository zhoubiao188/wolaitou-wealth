package com.wolaitou.order.domain;

import com.wolaitou.common.jpa.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "recharges")
public class Recharge extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "recharge_no", nullable = false, unique = true, length = 32)
    private String rechargeNo;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    /**
     * ALIPAY / WECHAT
     */
    @Column(nullable = false, length = 16)
    private String channel = "ALIPAY";

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private RechargeStatus status = RechargeStatus.PENDING;

    @Column(name = "payment_no", length = 32)
    private String paymentNo;
}
