package com.lonestack.keylime.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserPushSubscription {
    private Long id;
    private Long userId;
    private String endpoint;
    private String endpointHash;
    private String p256dh;
    private String auth;
    private String deviceName;
    private Long ct;
    private Long ut;
}
