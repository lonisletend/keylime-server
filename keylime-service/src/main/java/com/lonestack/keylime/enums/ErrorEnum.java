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
    CATEGORY_UPDATE_FAILED(3002, "分类更新失败!"),
    CATEGORY_DELETE_FAILED(3003, "分类删除失败!"),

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
