package com.lonestack.keylime.dto;

import lombok.Data;

@Data
public class PushSubscribeRequest {
    private String endpoint;
    private String p256dh;
    private String auth;
    private String deviceName;
}
