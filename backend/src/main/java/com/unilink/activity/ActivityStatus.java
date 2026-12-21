package com.unilink.activity;

/**
 * 活动状态：草稿 -> 已发布 / 已取消
 */
public enum ActivityStatus {
    /** 草稿（仅组织者可见） */
    DRAFT,
    /** 已发布（对学生公开） */
    PUBLISHED,
    /** 已取消 */
    CANCELLED
}
