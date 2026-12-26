package com.lonestack.keylime.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PushSubscriptionVo {
    private Long id;
    private String endpointHash;
    private String deviceName;
    private Long ct;
    private Long ut;
}
