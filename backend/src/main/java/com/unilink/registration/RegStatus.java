package com.unilink.registration;

/**
 * 报名状态：待审核 / 已通过 / 已拒绝 / 候补中 / 已取消
 */
public enum RegStatus {
    PENDING,
    APPROVED,
    REJECTED,
    WAITLIST,
    CANCELLED
}
