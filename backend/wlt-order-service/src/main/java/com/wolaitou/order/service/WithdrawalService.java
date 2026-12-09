package com.wolaitou.order.service;

import com.wolaitou.common.api.ApiResponse;
import com.wolaitou.common.api.PageResponse;
import com.wolaitou.common.exception.BusinessException;
import com.wolaitou.order.client.UserWalletClient;
import com.wolaitou.order.config.AlipayProperties;
import com.wolaitou.order.config.WechatPayProperties;
import com.wolaitou.order.domain.Withdrawal;
import com.wolaitou.order.domain.WithdrawalStatus;
import com.wolaitou.order.dto.AdminWithdrawalView;
import com.wolaitou.order.dto.WalletAccountView;
import com.wolaitou.order.dto.WalletBalanceResult;
import com.wolaitou.order.dto.WalletHoldRequest;
import com.wolaitou.order.dto.WithdrawalRequest;
import com.wolaitou.order.dto.WithdrawalView;
import com.wolaitou.order.repository.WithdrawalRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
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
public class WithdrawalService {

    private static final Logger log = LoggerFactory.getLogger(WithdrawalService.class);
    private static final BigDecimal MIN_AMOUNT = new BigDecimal("1.00");
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("50000.00");
    private static final BigDecimal WECHAT_REAL_NAME_THRESHOLD = new BigDecimal("2000.00");
    private static final String CHANNEL_ALIPAY = "ALIPAY";
    private static final String CHANNEL_WECHAT = "WECHAT";
    private static final String MODE_REAL = "REAL";
    private static final String MODE_MOCK = "MOCK";

    private final WithdrawalRepository withdrawalRepository;
    private final UserWalletClient userWalletClient;
    private final AlipayProperties alipayProperties;
    private final WechatPayProperties wechatPayProperties;

    public WithdrawalService(WithdrawalRepository withdrawalRepository,
                             UserWalletClient userWalletClient,
                             AlipayProperties alipayProperties,
                             WechatPayProperties wechatPayProperties) {
        this.withdrawalRepository = withdrawalRepository;
        this.userWalletClient = userWalletClient;
        this.alipayProperties = alipayProperties;
        this.wechatPayProperties = wechatPayProperties;
    }

    @Transactional
    public WithdrawalView create(Long userId, String username, WithdrawalRequest request) {
        String channel = normalizeChannel(request.channel());
        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_UP);
        if (amount.compareTo(MIN_AMOUNT) < 0 || amount.compareTo(MAX_AMOUNT) > 0) {
            throw BusinessException.badRequest("单次提现金额需在 1 - 50,000 元之间");
        }
        String account = trimToNull(request.account());
        String realName = trimToNull(request.realName());

        if (CHANNEL_ALIPAY.equals(channel)) {
            if (account == null) {
                throw BusinessException.badRequest("请填写支付宝账号");
            }
        } else {
            WalletAccountView wallet = requireWalletAccount(userId);
            if (!StringUtils.hasText(wallet.wechatOpenid())) {
                throw BusinessException.badRequest("当前账户未绑定微信，请先使用微信登录后再提现");
            }
            if (amount.compareTo(WECHAT_REAL_NAME_THRESHOLD) >= 0 && realName == null) {
                throw BusinessException.badRequest("微信提现 2,000 元及以上需填写真实姓名");
            }
        }

        String withdrawalNo = nextWithdrawalNo();
        String freezeReference = withdrawalNo + ":FREEZE";
        ApiResponse<WalletBalanceResult> freeze = userWalletClient.freeze(
                userId,
                new WalletHoldRequest(amount, freezeReference, "提现申请冻结")
        );
        if (freeze == null || freeze.data() == null) {
            throw new BusinessException(502, "冻结余额失败，请稍后重试");
        }
        if (!freeze.data().changed()) {
            throw BusinessException.conflict("提现申请重复，请重试");
        }

        Withdrawal withdrawal = new Withdrawal();
        withdrawal.setWithdrawalNo(withdrawalNo);
        withdrawal.setUserId(userId);
        withdrawal.setUsername(username);
        withdrawal.setAmount(amount);
        withdrawal.setChannel(channel);
        withdrawal.setAccount(CHANNEL_ALIPAY.equals(channel) ? account : null);
        withdrawal.setRealName(realName);
        withdrawal.setMode(isRealChannel(channel) ? MODE_REAL : MODE_MOCK);
        withdrawal.setStatus(WithdrawalStatus.PENDING_REVIEW);
        try {
            withdrawal = withdrawalRepository.save(withdrawal);
        } catch (RuntimeException ex) {
            releaseQuietly(userId, amount, withdrawalNo, "提现创建失败补偿解冻");
            throw ex;
        }
        return toView(withdrawal);
    }

    public PageResponse<WithdrawalView> list(Long userId, int page, int size) {
        PageRequest pageRequest = PageRequest.of(Math.max(page, 1) - 1, Math.min(Math.max(size, 1), 50));
        Page<Withdrawal> result = withdrawalRepository.findByUserIdOrderByCreatedAtDesc(userId, pageRequest);
        return PageResponse.from(result, this::toView);
    }

    public WithdrawalView detail(Long userId, String withdrawalNo) {
        return toView(requireUserWithdrawal(userId, withdrawalNo));
    }

    @Transactional
    public WithdrawalView cancel(Long userId, String withdrawalNo) {
        Withdrawal withdrawal = lockWithdrawal(withdrawalNo);
        if (!withdrawal.getUserId().equals(userId)) {
            throw BusinessException.notFound("提现单不存在");
        }
        if (withdrawal.getStatus() != WithdrawalStatus.PENDING_REVIEW) {
            throw BusinessException.conflict("当前状态不可取消提现");
        }
        withdrawal.setStatus(WithdrawalStatus.CANCELLED);
        withdrawalRepository.save(withdrawal);
        release(userId, withdrawal.getAmount(), withdrawalNo, "用户取消提现");
        return toView(withdrawal);
    }

    @Transactional
    public AdminWithdrawalView approve(String withdrawalNo, Long reviewerId, String reviewerName, String remark) {
        Withdrawal withdrawal = lockWithdrawal(withdrawalNo);
        if (withdrawal.getStatus() != WithdrawalStatus.PENDING_REVIEW) {
            throw BusinessException.conflict("该提现单已审核或已进入打款流程");
        }
        withdrawal.setStatus(WithdrawalStatus.APPROVED);
        withdrawal.setReviewerId(reviewerId);
        withdrawal.setReviewerName(reviewerName);
        withdrawal.setReviewRemark(trimToNull(remark));
        withdrawal.setReviewedAt(LocalDateTime.now());
        withdrawalRepository.save(withdrawal);
        return toAdminView(withdrawal);
    }

    @Transactional
    public AdminWithdrawalView reject(String withdrawalNo, Long reviewerId, String reviewerName, String remark) {
        String reviewRemark = trimToNull(remark);
        if (reviewRemark == null) {
            throw BusinessException.badRequest("驳回提现需填写原因");
        }
        Withdrawal withdrawal = lockWithdrawal(withdrawalNo);
        if (withdrawal.getStatus() != WithdrawalStatus.PENDING_REVIEW) {
            throw BusinessException.conflict("该提现单已审核或已进入打款流程");
        }
        withdrawal.setStatus(WithdrawalStatus.REJECTED);
        withdrawal.setReviewerId(reviewerId);
        withdrawal.setReviewerName(reviewerName);
        withdrawal.setReviewRemark(reviewRemark);
        withdrawal.setReviewedAt(LocalDateTime.now());
        withdrawalRepository.save(withdrawal);
        release(withdrawal.getUserId(), withdrawal.getAmount(), withdrawalNo, "提现驳回解冻");
        return toAdminView(withdrawal);
    }

    public PageResponse<AdminWithdrawalView> adminSearch(String keyword, String status, String channel,
                                                         int page, int size) {
        Specification<Withdrawal> specification = (root, query, cb) -> cb.conjunction();
        if (StringUtils.hasText(keyword)) {
            String value = keyword.trim();
            String like = "%" + value.toLowerCase(Locale.ROOT) + "%";
            specification = specification.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("withdrawalNo")), like),
                    cb.like(cb.lower(root.get("username")), like),
                    cb.like(cb.lower(root.get("account")), like)
            ));
        }
        if (StringUtils.hasText(status)) {
            WithdrawalStatus value;
            try {
                value = WithdrawalStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                throw BusinessException.badRequest("提现状态不正确");
            }
            specification = specification.and((root, query, cb) -> cb.equal(root.get("status"), value));
        }
        if (StringUtils.hasText(channel)) {
            String value = channel.trim().toUpperCase(Locale.ROOT);
            if (!CHANNEL_ALIPAY.equals(value) && !CHANNEL_WECHAT.equals(value)) {
                throw BusinessException.badRequest("提现渠道不正确");
            }
            specification = specification.and((root, query, cb) -> cb.equal(root.get("channel"), value));
        }
        PageRequest pageRequest = PageRequest.of(
                Math.max(page, 1) - 1,
                Math.min(Math.max(size, 1), 50),
                Sort.by(Sort.Direction.DESC, "createdAt")
        );
        Page<Withdrawal> result = withdrawalRepository.findAll(specification, pageRequest);
        return PageResponse.from(result, this::toAdminView);
    }

    public AdminWithdrawalView adminDetail(String withdrawalNo) {
        return withdrawalRepository.findByWithdrawalNo(withdrawalNo)
                .map(this::toAdminView)
                .orElseThrow(() -> BusinessException.notFound("提现单不存在"));
    }

    private Withdrawal requireUserWithdrawal(Long userId, String withdrawalNo) {
        return withdrawalRepository.findByWithdrawalNoAndUserId(withdrawalNo, userId)
                .orElseThrow(() -> BusinessException.notFound("提现单不存在"));
    }

    private Withdrawal lockWithdrawal(String withdrawalNo) {
        return withdrawalRepository.findByWithdrawalNoForUpdate(withdrawalNo)
                .orElseThrow(() -> BusinessException.notFound("提现单不存在"));
    }

    private WalletAccountView requireWalletAccount(Long userId) {
        ApiResponse<WalletAccountView> response = userWalletClient.walletAccount(userId);
        if (response == null || response.data() == null) {
            throw new BusinessException(502, "读取钱包账户失败，请稍后重试");
        }
        return response.data();
    }

    private void release(Long userId, BigDecimal amount, String withdrawalNo, String remark) {
        ApiResponse<WalletBalanceResult> response = userWalletClient.release(
                userId,
                new WalletHoldRequest(amount, withdrawalNo + ":RELEASE", remark)
        );
        if (response == null || response.data() == null) {
            throw new BusinessException(502, "解冻余额失败，请稍后重试");
        }
    }

    private void releaseQuietly(Long userId, BigDecimal amount, String withdrawalNo, String remark) {
        try {
            release(userId, amount, withdrawalNo, remark);
        } catch (Exception ex) {
            log.error("提现冻结补偿解冻失败 userId={} withdrawalNo={}: {}", userId, withdrawalNo, ex.getMessage(), ex);
        }
    }

    private boolean isRealChannel(String channel) {
        if (CHANNEL_WECHAT.equals(channel)) {
            return wechatPayProperties.isTransferEnabled();
        }
        return alipayProperties.isEnabled() && alipayProperties.isTransferEnabled();
    }

    private String normalizeChannel(String channel) {
        String value = channel == null ? "" : channel.trim().toUpperCase(Locale.ROOT);
        if (!CHANNEL_ALIPAY.equals(value) && !CHANNEL_WECHAT.equals(value)) {
            throw BusinessException.badRequest("提现渠道仅支持支付宝或微信");
        }
        return value;
    }

    private String nextWithdrawalNo() {
        String prefix = "WD" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        for (int attempt = 0; attempt < 20; attempt++) {
            String withdrawalNo = prefix + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
            if (!withdrawalRepository.existsByWithdrawalNo(withdrawalNo)) {
                return withdrawalNo;
            }
        }
        throw new BusinessException(500, "生成提现单号失败，请重试");
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private String maskAccount(String account) {
        if (!StringUtils.hasText(account)) {
            return null;
        }
        String value = account.trim();
        if (value.length() <= 4) {
            return "****";
        }
        int keep = Math.min(4, value.length() / 3);
        return value.substring(0, keep) + "****" + value.substring(value.length() - keep);
    }

    private WithdrawalView toView(Withdrawal withdrawal) {
        return new WithdrawalView(
                withdrawal.getWithdrawalNo(),
                withdrawal.getAmount(),
                withdrawal.getChannel(),
                maskAccount(withdrawal.getAccount()),
                withdrawal.getStatus().name(),
                withdrawal.getReviewRemark(),
                withdrawal.getFailReason(),
                MODE_MOCK.equals(withdrawal.getMode()),
                withdrawal.getCreatedAt(),
                withdrawal.getReviewedAt()
        );
    }

    private AdminWithdrawalView toAdminView(Withdrawal withdrawal) {
        return new AdminWithdrawalView(
                withdrawal.getId(),
                withdrawal.getWithdrawalNo(),
                withdrawal.getUserId(),
                withdrawal.getUsername(),
                withdrawal.getAmount(),
                withdrawal.getChannel(),
                withdrawal.getAccount(),
                withdrawal.getRealName(),
                withdrawal.getMode(),
                withdrawal.getStatus().name(),
                withdrawal.getReviewerName(),
                withdrawal.getReviewRemark(),
                withdrawal.getReviewedAt(),
                withdrawal.getTransferNo(),
                withdrawal.getTransferBillNo(),
                withdrawal.getPackageInfo(),
                withdrawal.getFailReason(),
                withdrawal.getTransferRequestedAt(),
                withdrawal.getRetryCount(),
                withdrawal.getCreatedAt(),
                withdrawal.getUpdatedAt()
        );
    }
}
