package com.wolaitou.order.dto;

import java.math.BigDecimal;

/**
 * 用户服务内部钱包视图，order-service 通过 Feign 读取微信 openid 并展示余额。
 */
public record WalletAccountView(
        Long id,
        String username,
        BigDecimal balance,
        BigDecimal frozenBalance,
        String wechatOpenid
) {
}
