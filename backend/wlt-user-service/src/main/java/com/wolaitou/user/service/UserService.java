package com.wolaitou.user.service;

import com.wolaitou.common.api.PageResponse;
import com.wolaitou.common.exception.BusinessException;
import com.wolaitou.user.domain.Role;
import com.wolaitou.user.domain.User;
import com.wolaitou.user.dto.ChangePasswordRequest;
import com.wolaitou.user.dto.CreateUserRequest;
import com.wolaitou.user.dto.UpdateProfileRequest;
import com.wolaitou.user.domain.WalletTransaction;
import com.wolaitou.user.dto.UserAccount;
import com.wolaitou.user.dto.UserProfile;
import com.wolaitou.user.dto.UserStats;
import com.wolaitou.user.dto.WalletAccountView;
import com.wolaitou.user.dto.WalletBalanceResult;
import com.wolaitou.user.dto.WalletCreditRequest;
import com.wolaitou.user.dto.WalletCreditResult;
import com.wolaitou.user.dto.WalletHoldRequest;
import com.wolaitou.user.dto.WechatUserRequest;
import com.wolaitou.user.repository.RoleRepository;
import com.wolaitou.user.repository.UserRepository;
import com.wolaitou.user.repository.WalletTransactionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
@Transactional(readOnly = true)
public class UserService {

    private static final String DEFAULT_ROLE = "ROLE_USER";
    private static final String BUILT_IN_ADMIN = "admin";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final WalletTransactionRepository walletTransactionRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       WalletTransactionRepository walletTransactionRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.walletTransactionRepository = walletTransactionRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public UserProfile getProfile(Long userId) {
        return toProfile(requireUser(userId));
    }

    @Transactional
    public UserProfile updateProfile(Long userId, UpdateProfileRequest request) {
        User user = requireUser(userId);
        if (StringUtils.hasText(request.phone()) && !request.phone().equals(user.getPhone())) {
            if (userRepository.existsByPhone(request.phone())) {
                throw BusinessException.conflict("该手机号已被其他账户使用");
            }
            user.setPhone(request.phone());
        }
        if (request.email() != null) {
            user.setEmail(StringUtils.hasText(request.email()) ? request.email().trim() : null);
        }
        if (request.avatar() != null) {
            user.setAvatar(request.avatar());
        }
        return toProfile(userRepository.save(user));
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = requireUser(userId);
        if (!passwordEncoder.matches(request.oldPassword(), user.getPassword())) {
            throw BusinessException.badRequest("原密码不正确");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPassword())) {
            throw BusinessException.badRequest("新密码不能与原密码相同");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }

    public UserAccount findAccountByWechatOpenid(String openid) {
        return userRepository.findByWechatOpenid(openid).map(this::toAccount).orElse(null);
    }

    @Transactional
    public UserAccount createWechatUser(WechatUserRequest request) {
        if (!StringUtils.hasText(request.openid())) {
            throw BusinessException.badRequest("微信 openid 不能为空");
        }
        return userRepository.findByWechatOpenid(request.openid())
                .map(this::toAccount)
                .orElseGet(() -> {
                    Role role = roleRepository.findByCode(DEFAULT_ROLE)
                            .orElseThrow(() -> new IllegalStateException("缺少默认角色 " + DEFAULT_ROLE));
                    User user = new User();
                    user.setUsername(generateWechatUsername(request.nickname(), request.openid()));
                    user.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
                    user.setAvatar(request.avatar());
                    user.setStatus(0);
                    user.setWechatOpenid(request.openid());
                    user.setWechatUnionid(request.unionid());
                    user.getRoles().add(role);
                    return toAccount(userRepository.save(user));
                });
    }

    /**
     * 钱包入账，referenceNo 唯一，保证支付回调重复通知不会重复加钱。
     */
    @Transactional
    public WalletCreditResult creditWallet(Long userId, WalletCreditRequest request) {
        if (walletTransactionRepository.existsByReferenceNo(request.referenceNo().trim())) {
            User user = requireUser(userId);
            return new WalletCreditResult(nvl(user.getBalance()), false);
        }
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> BusinessException.notFound("用户不存在"));
        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_UP);
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw BusinessException.badRequest("入账金额必须大于 0");
        }
        BigDecimal balance = nvl(user.getBalance()).add(amount);
        user.setBalance(balance);
        userRepository.save(user);

        WalletTransaction transaction = new WalletTransaction();
        transaction.setUserId(userId);
        transaction.setType("RECHARGE");
        transaction.setAmount(amount);
        transaction.setReferenceNo(request.referenceNo().trim());
        transaction.setRemark(request.remark());
        walletTransactionRepository.save(transaction);
        return new WalletCreditResult(balance, true);
    }

    public WalletAccountView getWalletAccount(Long userId) {
        User user = requireUser(userId);
        return new WalletAccountView(
                user.getId(),
                user.getUsername(),
                nvl(user.getBalance()),
                nvl(user.getFrozenBalance()),
                user.getWechatOpenid()
        );
    }

    /**
     * 提现申请：可用余额转入冻结余额。
     */
    @Transactional
    public WalletBalanceResult freezeWallet(Long userId, WalletHoldRequest request) {
        return applyWalletHold(userId, request, "WITHDRAW_FREEZE", HoldAction.FREEZE);
    }

    /**
     * 提现驳回/失败：冻结余额退回可用余额。
     */
    @Transactional
    public WalletBalanceResult releaseWallet(Long userId, WalletHoldRequest request) {
        return applyWalletHold(userId, request, "WITHDRAW_RELEASE", HoldAction.RELEASE);
    }

    /**
     * 提现成功：扣除冻结余额，总资产减少。
     */
    @Transactional
    public WalletBalanceResult settleWallet(Long userId, WalletHoldRequest request) {
        return applyWalletHold(userId, request, "WITHDRAW_SETTLE", HoldAction.SETTLE);
    }

    private WalletBalanceResult applyWalletHold(Long userId, WalletHoldRequest request, String type, HoldAction action) {
        String referenceNo = request.referenceNo().trim();
        if (walletTransactionRepository.existsByReferenceNo(referenceNo)) {
            User current = requireUser(userId);
            return new WalletBalanceResult(nvl(current.getBalance()), nvl(current.getFrozenBalance()), false);
        }

        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> BusinessException.notFound("用户不存在"));
        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_UP);
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw BusinessException.badRequest("金额必须大于 0");
        }
        BigDecimal balance = nvl(user.getBalance());
        BigDecimal frozen = nvl(user.getFrozenBalance());

        switch (action) {
            case FREEZE -> {
                if (balance.compareTo(amount) < 0) {
                    throw BusinessException.badRequest("可用余额不足");
                }
                balance = balance.subtract(amount);
                frozen = frozen.add(amount);
            }
            case RELEASE -> {
                if (frozen.compareTo(amount) < 0) {
                    throw BusinessException.badRequest("冻结余额不足");
                }
                frozen = frozen.subtract(amount);
                balance = balance.add(amount);
            }
            case SETTLE -> {
                if (frozen.compareTo(amount) < 0) {
                    throw BusinessException.badRequest("冻结余额不足");
                }
                frozen = frozen.subtract(amount);
            }
        }

        user.setBalance(balance);
        user.setFrozenBalance(frozen);
        userRepository.save(user);

        WalletTransaction transaction = new WalletTransaction();
        transaction.setUserId(userId);
        transaction.setType(type);
        transaction.setAmount(amount);
        transaction.setReferenceNo(referenceNo);
        transaction.setRemark(request.remark());
        walletTransactionRepository.save(transaction);
        return new WalletBalanceResult(balance, frozen, true);
    }

    public UserAccount findAccountByUsername(String username) {
        return userRepository.findByUsername(username).map(this::toAccount).orElse(null);
    }

    public UserAccount findAccountByPhone(String phone) {
        return userRepository.findByPhone(phone).map(this::toAccount).orElse(null);
    }

    @Transactional
    public UserAccount createUser(CreateUserRequest request) {
        String username = request.username().trim();
        if (userRepository.existsByUsername(username)) {
            throw BusinessException.conflict("该用户名已被使用");
        }
        if (userRepository.existsByPhone(request.phone())) {
            throw BusinessException.conflict("该手机号已被使用");
        }
        Role role = roleRepository.findByCode(DEFAULT_ROLE)
                .orElseThrow(() -> new IllegalStateException("缺少默认角色 " + DEFAULT_ROLE));

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setEmail(StringUtils.hasText(request.email()) ? request.email().trim() : null);
        user.setPhone(request.phone());
        user.setStatus(0);
        user.getRoles().add(role);
        return toAccount(userRepository.save(user));
    }

    @Transactional
    public void updatePassword(Long userId, String rawPassword) {
        User user = requireUser(userId);
        user.setPassword(passwordEncoder.encode(rawPassword));
        userRepository.save(user);
    }

    @Transactional
    public void markLogin(Long userId) {
        User user = requireUser(userId);
        user.setLastLoginAt(java.time.LocalDateTime.now());
        userRepository.save(user);
    }

    public PageResponse<UserProfile> search(String keyword, Integer status, int page, int size) {
        Specification<User> specification = (root, query, cb) -> cb.conjunction();
        if (StringUtils.hasText(keyword)) {
            String value = keyword.trim();
            String like = "%" + value.toLowerCase(Locale.ROOT) + "%";
            specification = specification.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("username")), like),
                    cb.like(cb.lower(root.get("email")), like),
                    cb.like(root.get("phone"), "%" + value + "%")
            ));
        }
        if (status != null) {
            specification = specification.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        PageRequest pageRequest = PageRequest.of(Math.max(page, 1) - 1, clampSize(size),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<User> result = userRepository.findAll(specification, pageRequest);
        return PageResponse.from(result, this::toProfile);
    }

    @Transactional
    public UserProfile updateStatus(Long userId, Integer status) {
        User user = requireUser(userId);
        ensureNotBuiltInAdmin(user);
        if (status == null || (status != 0 && status != 1)) {
            throw BusinessException.badRequest("状态值不正确");
        }
        user.setStatus(status);
        return toProfile(userRepository.save(user));
    }

    @Transactional
    public UserProfile updateRole(Long userId, String roleCode) {
        User user = requireUser(userId);
        ensureNotBuiltInAdmin(user);
        String normalized = roleCode.trim().toUpperCase(Locale.ROOT);
        if (!normalized.startsWith("ROLE_")) {
            normalized = "ROLE_" + normalized;
        }
        Role role = roleRepository.findByCode(normalized)
                .orElseThrow(() -> BusinessException.badRequest("角色不存在"));
        user.getRoles().clear();
        user.getRoles().add(role);
        return toProfile(userRepository.save(user));
    }

    public UserStats stats() {
        return new UserStats(
                userRepository.count(),
                userRepository.countByStatus(0),
                userRepository.countByStatus(1),
                userRepository.countByCreatedAtGreaterThanEqual(LocalDate.now().atStartOfDay())
        );
    }

    private User requireUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> BusinessException.notFound("用户不存在"));
    }

    private void ensureNotBuiltInAdmin(User user) {
        if (BUILT_IN_ADMIN.equals(user.getUsername())) {
            throw BusinessException.forbidden("内置管理员账户不可执行此操作");
        }
    }

    private UserProfile toProfile(User user) {
        return new UserProfile(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getPhone(),
                user.getAvatar(),
                nvl(user.getBalance()),
                nvl(user.getFrozenBalance()),
                user.getWechatOpenid() != null,
                user.getStatus(),
                roleCodes(user),
                user.getCreatedAt(),
                user.getLastLoginAt()
        );
    }

    private UserAccount toAccount(User user) {
        return new UserAccount(
                user.getId(),
                user.getUsername(),
                user.getPassword(),
                user.getEmail(),
                user.getPhone(),
                user.getStatus(),
                user.getAvatar(),
                nvl(user.getBalance()),
                roleCodes(user),
                user.getCreatedAt()
        );
    }

    private String generateWechatUsername(String nickname, String openid) {
        String base = nickname == null ? "" : nickname.replaceAll("[^\\u4e00-\\u9fa5A-Za-z0-9_]", "").trim();
        if (base.isEmpty()) {
            base = "微信用户" + openid.substring(Math.max(0, openid.length() - 4));
        }
        if (base.length() > 24) {
            base = base.substring(0, 24);
        }
        if (!userRepository.existsByUsername(base)) {
            return base;
        }
        for (int attempt = 0; attempt < 20; attempt++) {
            String candidate = base + ThreadLocalRandom.current().nextInt(1000, 10000);
            if (!userRepository.existsByUsername(candidate)) {
                return candidate;
            }
        }
        return "wx_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private List<String> roleCodes(User user) {
        return user.getRoles().stream()
                .map(Role::getCode)
                .sorted(Comparator.naturalOrder())
                .toList();
    }

    private int clampSize(int size) {
        return Math.min(Math.max(size, 1), 100);
    }

    private enum HoldAction {
        FREEZE, RELEASE, SETTLE
    }
}
