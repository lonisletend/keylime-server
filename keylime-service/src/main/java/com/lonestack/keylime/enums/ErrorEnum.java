package com.lonestack.keylime.enums;

import com.lonestack.keylime.exception.BizException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ErrorEnum {

    // Common 1---
    AUTH_TOKEN_EXPIRED(1001, "登录已过期!"),
    UNKNOWN_EXCEPTION(1101, "未知异常!"),
    ILLEGAL_ARGUMENT(1102, "参数错误!"),

    // User 2---


    // Category 3---
    CATEGORY_NAME_EXIST(3001, "分类已存在!"),
    CATEGORY_UPDATE_FAILED(3002, "分类不存在, 更新失败!"),
    CATEGORY_DELETE_FAILED(3003, "分类不存在, 删除失败!"),
    CATEGORY_HAS_PLANS(3004, "该分类下仍有关联计划，请先迁移计划后再删除!"),
    CATEGORY_TARGET_NOT_EXIST(3005, "目标迁移分类不存在!"),


    // Plan 4---
    PLAN_TITLE_EXIST(4001, "当前计划名称已存在!"),
    PLAN_UPDATE_FAILED(4002, "计划不存在, 更新失败!"),
    PLAN_DELETE_FAILED(4003, "计划不存在, 删除失败!"),
    PLAN_START_END_TIME_NOT_VALID(4004, "计划开始结束时间错误!"),
    PLAN_CATEGORY_NOT_EXIST(4005, "计划指定的分类不存在!"),
    PLAN_NOT_EXIST(4006, "计划不存在!"),
    PLAN_ARCHIVE_FAILED(4007, "计划不存在, 归档失败!"),

    // Task 5---
    TASK_PLAN_NOT_EXIST(5001, "任务所属计划不存在!"),
    TASK_NOT_EXIST(5002, "任务不存在!"),
    TASK_TITLE_EXIST(5003, "当前任务名称已存在!"),
    TASK_UPDATE_FAILED(5004, "任务不存在, 更新失败!"),
    TASK_DELETE_FAILED(5005, "任务不存在, 删除失败!"),
    TASK_TRANSFER_TITLE_EXIST(5006, "目标计划中已存在同名任务!"),

    // Push 6---
    PUSH_NOT_ENABLED(6001, "服务端未配置 Web Push 推送密钥!"),
    PUSH_SUBSCRIPTION_INVALID(6002, "推送订阅参数不合法!"),
    PUSH_SUBSCRIPTION_NOT_FOUND(6003, "推送订阅不存在!"),

    // Recurring Task 7---
    RECURRING_TASK_NOT_EXIST(7001, "循环任务规则不存在!"),
    RECURRING_TASK_UPDATE_FAILED(7002, "循环任务规则更新失败!"),
    RECURRING_TASK_DELETE_FAILED(7003, "循环任务规则删除失败!"),
    RECURRING_TASK_RULE_INVALID(7004, "循环任务规则参数不合法!"),


    ;
    private final int code;
    private final String message;

    public BizException bizException() {
        return new BizException(code, message);
    }

    public BizException bizException(String extraMessage) {
        return new BizException(code, message + extraMessage);
    }

}
