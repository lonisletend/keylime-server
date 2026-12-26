package com.lonestack.keylime.push;

import com.lonestack.keylime.config.WebPushProperties;
import com.lonestack.keylime.model.UserPushSubscription;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import nl.martijndwars.webpush.Encoding;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.PushService;
import nl.martijndwars.webpush.Subscription;
import nl.martijndwars.webpush.Urgency;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.security.Security;

@Slf4j
@Component
public class WebPushClientImpl implements WebPushClient {

    private final CloseableHttpClient httpClient;
    private final PushService pushService;

    public WebPushClientImpl(WebPushProperties properties) {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }

        RequestConfig requestConfig = RequestConfig.custom()
                .setConnectTimeout(properties.getConnectTimeoutMs())
                .setConnectionRequestTimeout(properties.getConnectTimeoutMs())
                .setSocketTimeout(properties.getSocketTimeoutMs())
                .build();
        this.httpClient = HttpClients.custom()
                .setDefaultRequestConfig(requestConfig)
                .build();

        PushService initialized = null;
        if (properties.isConfigured()) {
            try {
                initialized = new PushService(
                        properties.getVapidPublicKey().trim(),
                        properties.getVapidPrivateKey().trim(),
                        properties.getVapidSubject().trim()
                );
                log.info("Web Push service initialized with subject={}", properties.getVapidSubject().trim());
            } catch (Exception e) {
                log.error("Failed to initialize Web Push service with configured VAPID keys; push disabled.", e);
            }
        } else {
            log.info("Web Push VAPID keys not configured; push reminders are disabled.");
        }
        this.pushService = initialized;
    }

    @PreDestroy
    public void close() {
        try {
            httpClient.close();
        } catch (IOException e) {
            log.warn("Failed to close Web Push HTTP client cleanly", e);
        }
    }

    @Override
    public boolean isEnabled() {
        return pushService != null;
    }

    @Override
    public PushSendResult send(UserPushSubscription subscription, String payloadJson) {
        if (!isEnabled()) {
            return PushSendResult.failed(0, "Web Push not enabled");
        }
        try {
            Subscription wpSub = new Subscription(
                    subscription.getEndpoint(),
                    new Subscription.Keys(subscription.getP256dh(), subscription.getAuth())
            );
            Notification notification = new Notification(wpSub, payloadJson, Urgency.HIGH);
            HttpPost post = pushService.preparePost(notification, Encoding.AES128GCM);
            try (CloseableHttpResponse response = httpClient.execute(post)) {
                int statusCode = response.getStatusLine().getStatusCode();
                EntityUtils.consumeQuietly(response.getEntity());
                if (statusCode >= 200 && statusCode < 300) {
                    return PushSendResult.success(statusCode);
                }
                if (statusCode == 404 || statusCode == 410) {
                    return PushSendResult.expired(statusCode);
                }
                log.warn("Web Push returned non-success status={} for subscriptionId={}", statusCode, subscription.getId());
                return PushSendResult.failed(statusCode, "HTTP " + statusCode);
            }
        } catch (Exception e) {
            log.warn("Web Push send failed for subscriptionId={}: {}", subscription.getId(), e.getMessage());
            return PushSendResult.failed(0, e.getMessage());
        }
    }
}
