package com.wolaitou.user.dto;

import java.math.BigDecimal;

/**
 * 内部钱包账户视图，供订单服务发起提现时读取微信 openid。
 */
public record WalletAccountView(
        Long id,
        String username,
        BigDecimal balance,
        BigDecimal frozenBalance,
        String wechatOpenid
) {
}
