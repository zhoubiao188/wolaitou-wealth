package com.wolaitou.order.service;

import com.wolaitou.common.api.ApiResponse;
import com.wolaitou.order.client.UserWalletClient;
import com.wolaitou.order.domain.Withdrawal;
import com.wolaitou.order.domain.WithdrawalStatus;
import com.wolaitou.order.dto.TransferResult;
import com.wolaitou.order.dto.WalletAccountView;
import com.wolaitou.order.repository.WithdrawalRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 提现打款任务：审核通过的提现单自动发起渠道转账，处理中的单据定时查单。
 */
@Service
public class WithdrawalTransferJob {

    private static final Logger log = LoggerFactory.getLogger(WithdrawalTransferJob.class);
    private static final String CHANNEL_WECHAT = "WECHAT";

    private final WithdrawalRepository withdrawalRepository;
    private final WithdrawalTransferService transferService;
    private final UserWalletClient userWalletClient;
    private final WechatPayGateway wechatPayGateway;
    private final AlipayTransferGateway alipayTransferGateway;

    public WithdrawalTransferJob(WithdrawalRepository withdrawalRepository,
                                 WithdrawalTransferService transferService,
                                 UserWalletClient userWalletClient,
                                 WechatPayGateway wechatPayGateway,
                                 AlipayTransferGateway alipayTransferGateway) {
        this.withdrawalRepository = withdrawalRepository;
        this.transferService = transferService;
        this.userWalletClient = userWalletClient;
        this.wechatPayGateway = wechatPayGateway;
        this.alipayTransferGateway = alipayTransferGateway;
    }

    @Scheduled(fixedDelayString = "${wlt.withdrawal.scan-ms:15000}", initialDelayString = "15000")
    public void scan() {
        List<Withdrawal> approved = withdrawalRepository.findByStatusInOrderByCreatedAtAsc(
                List.of(WithdrawalStatus.APPROVED), PageRequest.of(0, 10));
        for (Withdrawal withdrawal : approved) {
            try {
                process(withdrawal.getWithdrawalNo());
            } catch (Exception ex) {
                log.error("处理提现打款失败 withdrawalNo={}: {}", withdrawal.getWithdrawalNo(), ex.getMessage(), ex);
            }
        }

        List<Withdrawal> pending = withdrawalRepository.findByStatusInOrderByCreatedAtAsc(
                List.of(WithdrawalStatus.PROCESSING, WithdrawalStatus.WAIT_USER_CONFIRM), PageRequest.of(0, 20));
        for (Withdrawal withdrawal : pending) {
            try {
                transferService.syncOne(withdrawal.getWithdrawalNo());
            } catch (Exception ex) {
                log.warn("同步提现状态失败 withdrawalNo={}: {}", withdrawal.getWithdrawalNo(), ex.getMessage());
            }
        }
    }

    private void process(String withdrawalNo) {
        WithdrawalTransferService.TransferContext context = transferService.prepare(withdrawalNo);
        if (context == null) {
            return;
        }
        if (context.mock()) {
            String mockNo = "MOCK" + withdrawalNo;
            transferService.applyResult(withdrawalNo, TransferResult.success(mockNo, mockNo));
            return;
        }

        Withdrawal withdrawal = withdrawalRepository.findByWithdrawalNo(withdrawalNo).orElse(null);
        if (withdrawal == null) {
            return;
        }

        TransferResult result;
        if (CHANNEL_WECHAT.equals(context.channel())) {
            ApiResponse<WalletAccountView> walletResponse = userWalletClient.walletAccount(context.userId());
            WalletAccountView wallet = walletResponse == null ? null : walletResponse.data();
            if (wallet == null || !StringUtils.hasText(wallet.wechatOpenid())) {
                result = TransferResult.failed("用户未绑定微信，无法打款");
            } else {
                result = wechatPayGateway.createTransfer(withdrawal, wallet.wechatOpenid());
            }
        } else {
            result = alipayTransferGateway.transfer(withdrawal);
        }
        transferService.applyResult(withdrawalNo, result);
        log.info("提现打款处理完成 withdrawalNo={} channel={} state={}",
                withdrawalNo, context.channel(), result.state());
    }
}
