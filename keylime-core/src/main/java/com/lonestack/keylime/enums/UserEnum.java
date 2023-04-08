package com.lonestack.keylime.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

public final class UserEnum {

    @Getter
    @RequiredArgsConstructor
    public enum Role {
        NORMAL(0, "normal"),
        ;

        private final Integer key;
        private final String name;

    }

}
