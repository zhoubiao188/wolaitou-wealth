package com.wolaitou.order.domain;

public enum WithdrawalStatus {
    PENDING_REVIEW,
    APPROVED,
    PROCESSING,
    WAIT_USER_CONFIRM,
    SUCCESS,
    FAILED,
    REJECTED,
    CANCELLED
}
