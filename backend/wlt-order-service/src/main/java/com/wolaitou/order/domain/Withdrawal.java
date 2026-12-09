package com.wolaitou.order.domain;

import com.wolaitou.common.jpa.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 提现申请。资金在申请时从可用余额转入冻结余额，审核通过后由定时任务打款。
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "withdrawals")
public class Withdrawal extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "withdrawal_no", nullable = false, unique = true, length = 32)
    private String withdrawalNo;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(length = 64)
    private String username;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal amount;

    /**
     * ALIPAY / WECHAT
     */
    @Column(nullable = false, length = 16)
    private String channel;

    /**
     * 支付宝登录号；微信提现为空。
     */
    @Column(length = 128)
    private String account;

    @Column(name = "real_name", length = 64)
    private String realName;

    /**
     * MOCK / REAL
     */
    @Column(nullable = false, length = 16)
    private String mode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private WithdrawalStatus status = WithdrawalStatus.PENDING_REVIEW;

    @Column(name = "reviewer_id")
    private Long reviewerId;

    @Column(name = "reviewer_name", length = 64)
    private String reviewerName;

    @Column(name = "review_remark", length = 255)
    private String reviewRemark;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    /**
     * 渠道流水号：支付宝 order_id / 微信 transfer_bill_no。
     */
    @Column(name = "transfer_no", length = 64)
    private String transferNo;

    @Column(name = "transfer_bill_no", length = 64)
    private String transferBillNo;

    /**
     * 微信「待用户确认」时返回的 package_info，仅用于排查和展示。
     */
    @Column(name = "package_info", length = 512)
    private String packageInfo;

    @Column(name = "fail_reason", length = 255)
    private String failReason;

    @Column(name = "transfer_requested_at")
    private LocalDateTime transferRequestedAt;

    @Column(name = "retry_count", nullable = false)
    private Integer retryCount = 0;
}
