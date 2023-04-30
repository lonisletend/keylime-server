package com.lonestack.keylime.tools;

import com.lonestack.keylime.enums.ErrorEnum;

public class BizAssert {

    public static void satisfy(boolean condition, ErrorEnum errorEnum) {
        if (!condition) {
            throw errorEnum.bizException();
        }
    }

    public static void satisfy(boolean condition, ErrorEnum errorEnum, String message) {
        if (!condition) {
            throw errorEnum.bizException(message);
        }
    }

}
