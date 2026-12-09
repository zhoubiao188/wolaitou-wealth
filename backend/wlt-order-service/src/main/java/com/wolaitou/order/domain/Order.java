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
@Table(name = "orders")
public class Order extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_no", nullable = false, unique = true, length = 32)
    private String orderNo;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 64)
    private String username;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "product_name", nullable = false, length = 128)
    private String productName;

    @Column(name = "product_image", length = 512)
    private String productImage;

    @Column(nullable = false, length = 64)
    private String bank;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal amount;

    @Column(name = "annual_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal annualRate;

    @Column(name = "term_days", nullable = false)
    private Integer termDays;

    @Column(name = "expected_interest", nullable = false, precision = 18, scale = 2)
    private BigDecimal expectedInterest;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private OrderStatus status = OrderStatus.PENDING_PAYMENT;

    @Column(name = "payment_channel", length = 32)
    private String paymentChannel;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    /**
     * 起息时间，来自产品快照
     */
    @Column(name = "interest_start_at")
    private LocalDateTime interestStartAt;

    /**
     * 产品到期时间，来自产品快照
     */
    @Column(name = "maturity_at")
    private LocalDateTime maturityAt;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    @Version
    @Column(nullable = false)
    private Long version;
}
