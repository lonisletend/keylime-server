package com.lonestack.keylime.dto;

import lombok.Data;

@Data
public class PushUnsubscribeRequest {
    private Long id;
    private String endpoint;
}
