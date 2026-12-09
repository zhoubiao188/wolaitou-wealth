package com.wolaitou.user.dto;

import java.math.BigDecimal;

/**
 * 钱包变动结果。changed=false 表示重复流水号，未重复扣减/释放。
 */
public record WalletBalanceResult(
        BigDecimal balance,
        BigDecimal frozenBalance,
        boolean changed
) {
}
