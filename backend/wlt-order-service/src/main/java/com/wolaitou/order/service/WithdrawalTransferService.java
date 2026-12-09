package com.wolaitou.order.service;

import com.wolaitou.common.api.ApiResponse;
import com.wolaitou.common.exception.BusinessException;
import com.wolaitou.order.client.UserWalletClient;
import com.wolaitou.order.domain.Withdrawal;
import com.wolaitou.order.domain.WithdrawalStatus;
import com.wolaitou.order.dto.TransferResult;
import com.wolaitou.order.dto.WalletBalanceResult;
import com.wolaitou.order.dto.WalletHoldRequest;
import com.wolaitou.order.repository.WithdrawalRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * 提现状态推进与资金结算。所有方法独立事务，供定时任务和回调调用。
 */
@Service
public class WithdrawalTransferService {

    private static final Logger log = LoggerFactory.getLogger(WithdrawalTransferService.class);
    private static final String CHANNEL_WECHAT = "WECHAT";
    private static final String MODE_MOCK = "MOCK";

    private final WithdrawalRepository withdrawalRepository;
    private final UserWalletClient userWalletClient;
    private final WechatPayGateway wechatPayGateway;
    private final AlipayTransferGateway alipayTransferGateway;

    public WithdrawalTransferService(WithdrawalRepository withdrawalRepository,
                                     UserWalletClient userWalletClient,
                                     WechatPayGateway wechatPayGateway,
                                     AlipayTransferGateway alipayTransferGateway) {
        this.withdrawalRepository = withdrawalRepository;
        this.userWalletClient = userWalletClient;
        this.wechatPayGateway = wechatPayGateway;
        this.alipayTransferGateway = alipayTransferGateway;
    }

    /**
     * 将 APPROVED 的提现单原子地推进到 PROCESSING，返回打款上下文。
     * 外部渠道调用在事务外执行，避免本地事务持有时间过长。
     */
    @Transactional
    public TransferContext prepare(String withdrawalNo) {
        Withdrawal withdrawal = lock(withdrawalNo);
        if (withdrawal.getStatus() != WithdrawalStatus.APPROVED) {
            return null;
        }
        withdrawal.setStatus(WithdrawalStatus.PROCESSING);
        withdrawal.setTransferRequestedAt(LocalDateTime.now());
        withdrawal.setRetryCount((withdrawal.getRetryCount() == null ? 0 : withdrawal.getRetryCount()) + 1);
        withdrawalRepository.save(withdrawal);
        return new TransferContext(
                withdrawal.getWithdrawalNo(),
                withdrawal.getUserId(),
                withdrawal.getAmount(),
                withdrawal.getChannel(),
                withdrawal.getMode(),
                withdrawal.getAccount(),
                withdrawal.getRealName(),
                withdrawal.getRetryCount()
        );
    }

    @Transactional
    public void applyResult(String withdrawalNo, TransferResult result) {
        Withdrawal withdrawal = lock(withdrawalNo);
        applyResultLocked(withdrawal, result);
    }

    /**
     * 主动/定时同步已发起但未终态的提现单。
     */
    @Transactional
    public void syncOne(String withdrawalNo) {
        Withdrawal withdrawal = lock(withdrawalNo);
        if (withdrawal.getStatus() != WithdrawalStatus.PROCESSING
                && withdrawal.getStatus() != WithdrawalStatus.WAIT_USER_CONFIRM) {
            return;
        }
        if (MODE_MOCK.equals(withdrawal.getMode())) {
            applyResultLocked(withdrawal, mockSuccess(withdrawalNo));
            return;
        }
        TransferResult result;
        if (CHANNEL_WECHAT.equals(withdrawal.getChannel())) {
            result = wechatPayGateway.queryTransfer(withdrawalNo);
        } else {
            result = alipayTransferGateway.query(withdrawalNo);
        }
        applyResultLocked(withdrawal, result);
    }

    @Transactional
    public void syncForUser(Long userId, String withdrawalNo) {
        Withdrawal withdrawal = withdrawalRepository.findByWithdrawalNoAndUserId(withdrawalNo, userId)
                .orElseThrow(() -> BusinessException.notFound("提现单不存在"));
        if (withdrawal.getStatus() == WithdrawalStatus.PROCESSING
                || withdrawal.getStatus() == WithdrawalStatus.WAIT_USER_CONFIRM) {
            syncOne(withdrawalNo);
        }
    }

    /**
     * 微信商家转账结果通知。
     */
    @Transactional
    public void handleWechatNotify(WechatPayGateway.TransferNotify notify) {
        if (notify == null || notify.getOutBillNo() == null) {
            return;
        }
        Withdrawal withdrawal = withdrawalRepository.findByWithdrawalNoForUpdate(notify.getOutBillNo())
                .orElse(null);
        if (withdrawal == null) {
            log.warn("微信转账通知对应的提现单不存在 outBillNo={}", notify.getOutBillNo());
            return;
        }
        if (withdrawal.getStatus() == WithdrawalStatus.PENDING_REVIEW
                || withdrawal.getStatus() == WithdrawalStatus.APPROVED) {
            log.warn("提现单尚未审核或尚未发起打款，忽略转账通知 outBillNo={} status={}",
                    notify.getOutBillNo(), withdrawal.getStatus());
            return;
        }
        if (notify.getTransferAmount() != null) {
            int expected = withdrawal.getAmount().movePointRight(2).setScale(0, RoundingMode.HALF_UP).intValue();
            if (expected != notify.getTransferAmount()) {
                log.error("微信转账通知金额不匹配 outBillNo={} expected={} actual={}",
                        notify.getOutBillNo(), expected, notify.getTransferAmount());
                return;
            }
        }
        TransferResult result = new TransferResult(
                notify.getState(),
                notify.getTransferBillNo(),
                notify.getTransferBillNo(),
                null,
                notify.getFailReason()
        );
        applyResultLocked(withdrawal, result);
    }

    private void applyResultLocked(Withdrawal withdrawal, TransferResult result) {
        if (withdrawal.getStatus() == WithdrawalStatus.SUCCESS
                || withdrawal.getStatus() == WithdrawalStatus.FAILED
                || withdrawal.getStatus() == WithdrawalStatus.REJECTED
                || withdrawal.getStatus() == WithdrawalStatus.CANCELLED) {
            return;
        }
        if (result == null) {
            return;
        }
        if (result.isSuccess()) {
            withdrawal.setStatus(WithdrawalStatus.SUCCESS);
            withdrawal.setTransferNo(result.transferNo());
            withdrawal.setTransferBillNo(result.transferBillNo());
            withdrawal.setFailReason(null);
            withdrawalRepository.save(withdrawal);
            settle(withdrawal);
            return;
        }
        if (result.isFailed()) {
            withdrawal.setStatus(WithdrawalStatus.FAILED);
            withdrawal.setTransferNo(result.transferNo());
            withdrawal.setTransferBillNo(result.transferBillNo());
            withdrawal.setFailReason(truncate(result.failReason(), 255));
            withdrawalRepository.save(withdrawal);
            release(withdrawal, "提现失败解冻");
            return;
        }
        if (result.isWaitUserConfirm()) {
            withdrawal.setStatus(WithdrawalStatus.WAIT_USER_CONFIRM);
            if (result.transferNo() != null) {
                withdrawal.setTransferNo(result.transferNo());
            }
            withdrawal.setTransferBillNo(result.transferBillNo());
            withdrawal.setPackageInfo(result.packageInfo());
            withdrawalRepository.save(withdrawal);
            return;
        }
        withdrawal.setStatus(WithdrawalStatus.PROCESSING);
        if (result.transferNo() != null) {
            withdrawal.setTransferNo(result.transferNo());
        }
        if (result.transferBillNo() != null) {
            withdrawal.setTransferBillNo(result.transferBillNo());
        }
        withdrawalRepository.save(withdrawal);
    }

    private void settle(Withdrawal withdrawal) {
        ApiResponse<WalletBalanceResult> response = userWalletClient.settle(
                withdrawal.getUserId(),
                new WalletHoldRequest(
                        withdrawal.getAmount(),
                        withdrawal.getWithdrawalNo() + ":SETTLE",
                        "提现成功结算"
                )
        );
        if (response == null || response.data() == null) {
            throw new BusinessException(502, "提现结算失败，请稍后重试");
        }
    }

    private void release(Withdrawal withdrawal, String remark) {
        ApiResponse<WalletBalanceResult> response = userWalletClient.release(
                withdrawal.getUserId(),
                new WalletHoldRequest(
                        withdrawal.getAmount(),
                        withdrawal.getWithdrawalNo() + ":RELEASE",
                        remark
                )
        );
        if (response == null || response.data() == null) {
            throw new BusinessException(502, "提现解冻失败，请稍后重试");
        }
    }

    private Withdrawal lock(String withdrawalNo) {
        return withdrawalRepository.findByWithdrawalNoForUpdate(withdrawalNo)
                .orElseThrow(() -> BusinessException.notFound("提现单不存在"));
    }

    private TransferResult mockSuccess(String withdrawalNo) {
        String mockNo = "MOCK" + withdrawalNo;
        return TransferResult.success(mockNo, mockNo);
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }

    public record TransferContext(
            String withdrawalNo,
            Long userId,
            BigDecimal amount,
            String channel,
            String mode,
            String account,
            String realName,
            Integer retryCount
    ) {
        public boolean mock() {
            return MODE_MOCK.equals(mode);
        }
    }
}
