package com.lonestack.keylime.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

@Data
@ConfigurationProperties(prefix = "keylime.push")
public class WebPushProperties {
    private String vapidPublicKey = "";
    private String vapidPrivateKey = "";
    private String vapidSubject = "mailto:admin@lonestack.com";
    private int advanceMinutes = 5;
    private int graceMinutes = 10;
    private long scanIntervalMs = 30000L;
    private int connectTimeoutMs = 5000;
    private int socketTimeoutMs = 5000;

    public boolean isConfigured() {
        return StringUtils.hasText(vapidPublicKey)
                && StringUtils.hasText(vapidPrivateKey)
                && StringUtils.hasText(vapidSubject);
    }
}
