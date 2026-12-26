package com.lonestack.keylime.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PushConfigVo {
    private boolean enabled;
    private String publicKey;
    private int advanceMinutes;
}
