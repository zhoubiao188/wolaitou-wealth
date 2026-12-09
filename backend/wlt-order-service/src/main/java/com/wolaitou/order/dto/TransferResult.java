package com.wolaitou.order.dto;

/**
 * 提现渠道返回的统一结果。state 使用渠道原始状态：
 * 支付宝 SUCCESS / FAIL / DEALING；
 * 微信 SUCCESS / FAIL / CANCELLED / WAIT_USER_CONFIRM / PROCESSING 等。
 */
public record TransferResult(
        String state,
        String transferNo,
        String transferBillNo,
        String packageInfo,
        String failReason
) {

    public static TransferResult success(String transferNo, String transferBillNo) {
        return new TransferResult("SUCCESS", transferNo, transferBillNo, null, null);
    }

    public static TransferResult failed(String failReason) {
        return new TransferResult("FAIL", null, null, null, failReason);
    }

    public static TransferResult processing(String transferNo, String transferBillNo) {
        return new TransferResult("PROCESSING", transferNo, transferBillNo, null, null);
    }

    public boolean isSuccess() {
        return "SUCCESS".equals(state);
    }

    public boolean isFailed() {
        return "FAIL".equals(state) || "CANCELLED".equals(state);
    }

    public boolean isWaitUserConfirm() {
        return "WAIT_USER_CONFIRM".equals(state);
    }
}
