package com.wolaitou.product.domain;

import com.wolaitou.common.jpa.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "products")
public class Product extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_code", nullable = false, unique = true, length = 32)
    private String code;

    @Column(nullable = false, length = 128)
    private String name;

    @Column(name = "image_url", length = 512)
    private String imageUrl;

    @Column(nullable = false, length = 64)
    private String bank;

    @Column(name = "annual_rate_min", nullable = false, precision = 5, scale = 2)
    private BigDecimal annualRateMin;

    @Column(name = "annual_rate_max", precision = 5, scale = 2)
    private BigDecimal annualRateMax;

    @Column(name = "yield_type", length = 64)
    private String yieldType;

    @Column(name = "term_days", nullable = false)
    private Integer termDays;

    @Column(name = "term_label", length = 32)
    private String termLabel;

    @Column(name = "min_amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal minAmount;

    @Column(name = "step_amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal stepAmount;

    @Column(name = "max_amount", precision = 18, scale = 2)
    private BigDecimal maxAmount;

    @Column(name = "risk_level", length = 32)
    private String riskLevel;

    @Column(length = 16)
    private String currency;

    @Column(length = 32)
    private String region;

    @Column(length = 16)
    private String redeemable;

    @Column(name = "early_termination", length = 16)
    private String earlyTermination;

    @Column(name = "purchase_object", length = 32)
    private String purchaseObject;

    @Column(name = "subscription_start")
    private LocalDate subscriptionStart;

    @Column(name = "subscription_end")
    private LocalDate subscriptionEnd;

    @Column(name = "interest_start")
    private LocalDate interestStart;

    @Column(name = "maturity_date")
    private LocalDate maturityDate;

    @Column(name = "attention_count", nullable = false)
    private Integer attentionCount = 0;

    @Column(name = "sales_count", nullable = false)
    private Long salesCount = 0L;

    @Column(nullable = false)
    private Boolean featured = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ProductStatus status = ProductStatus.ON_SALE;

    @Column(columnDefinition = "TEXT")
    private String description;
}
