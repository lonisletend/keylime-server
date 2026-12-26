package com.lonestack.keylime.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.config.WebPushProperties;
import com.lonestack.keylime.dto.PushSubscribeRequest;
import com.lonestack.keylime.dto.PushTestResultVo;
import com.lonestack.keylime.dto.PushUnsubscribeRequest;
import com.lonestack.keylime.exception.BizException;
import com.lonestack.keylime.mapper.UserPushSubscriptionMapper;
import com.lonestack.keylime.model.Task;
import com.lonestack.keylime.model.UserPushSubscription;
import com.lonestack.keylime.push.PushSendResult;
import com.lonestack.keylime.push.WebPushClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PushSubscriptionServiceImplTest {

    @Mock
    private UserPushSubscriptionMapper subscriptionMapper;

    @Mock
    private WebPushClient webPushClient;

    private PushSubscriptionServiceImpl service;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        WebPushProperties properties = new WebPushProperties();
        properties.setVapidPublicKey("pub-key");
        properties.setVapidPrivateKey("priv-key");
        properties.setAdvanceMinutes(5);
        service = new PushSubscriptionServiceImpl(subscriptionMapper, webPushClient, properties, objectMapper);
    }

    @Test
    void subscribe_upsertsWithSha256HashAndRejectsNonHttps() {
        when(webPushClient.isEnabled()).thenReturn(true);

        PushSubscribeRequest req = new PushSubscribeRequest();
        req.setEndpoint("https://fcm.googleapis.com/fcm/send/abc123");
        req.setP256dh("p256dh-value");
        req.setAuth("auth-value");
        req.setDeviceName("Linux Chrome");

        service.subscribe(10L, req);

        ArgumentCaptor<UserPushSubscription> captor = ArgumentCaptor.forClass(UserPushSubscription.class);
        verify(subscriptionMapper).upsert(captor.capture());
        assertEquals(10L, captor.getValue().getUserId());
        assertEquals(64, captor.getValue().getEndpointHash().length());
        assertEquals("Linux Chrome", captor.getValue().getDeviceName());

        PushSubscribeRequest invalid = new PushSubscribeRequest();
        invalid.setEndpoint("http://insecure.example.com/push");
        invalid.setP256dh("p256dh");
        invalid.setAuth("auth");

        assertThrows(BizException.class, () -> service.subscribe(10L, invalid));
    }

    @Test
    void unsubscribe_supportsIdAndEndpoint() {
        PushUnsubscribeRequest byId = new PushUnsubscribeRequest();
        byId.setId(99L);
        service.unsubscribe(10L, byId);
        verify(subscriptionMapper).deleteByIdAndUserId(99L, 10L);

        PushUnsubscribeRequest byEndpoint = new PushUnsubscribeRequest();
        byEndpoint.setEndpoint("https://web.push.apple.com/token");
        service.unsubscribe(10L, byEndpoint);
        verify(subscriptionMapper).deleteByUserIdAndEndpointHash(
                eq(10L),
                eq(PushSubscriptionServiceImpl.sha256Hex("https://web.push.apple.com/token"))
        );
    }

    @Test
    void sendTestNotification_countsSuccessAndRemoves410Subscription() {
        when(webPushClient.isEnabled()).thenReturn(true);
        UserPushSubscription valid = UserPushSubscription.builder().id(1L).userId(10L).endpoint("https://a.example").p256dh("p1").auth("a1").build();
        UserPushSubscription expired = UserPushSubscription.builder().id(2L).userId(10L).endpoint("https://b.example").p256dh("p2").auth("a2").build();

        when(subscriptionMapper.listByUserId(10L)).thenReturn(List.of(valid, expired));
        when(webPushClient.send(eq(valid), anyString())).thenReturn(PushSendResult.success(201));
        when(webPushClient.send(eq(expired), anyString())).thenReturn(PushSendResult.expired(410));

        Result<PushTestResultVo> result = service.sendTestNotification(10L, null);

        assertEquals(2, result.getData().getTotal());
        assertEquals(1, result.getData().getSuccess());
        assertEquals(1, result.getData().getRemovedInvalid());
        verify(subscriptionMapper).deleteById(2L);
    }

    @Test
    void sendTaskReminder_sendsExpectedJsonAndRemoves404Subscription() throws Exception {
        when(webPushClient.isEnabled()).thenReturn(true);
        UserPushSubscription sub = UserPushSubscription.builder()
                .id(7L)
                .userId(10L)
                .endpoint("https://web.push.apple.com/xyz")
                .p256dh("p")
                .auth("a")
                .build();
        Task task = Task.builder()
                .id(123L)
                .userId(10L)
                .title("准备周会")
                .scheduleTime(1798272000)
                .build();

        when(subscriptionMapper.listByUserId(10L)).thenReturn(List.of(sub));
        when(webPushClient.send(eq(sub), anyString())).thenReturn(PushSendResult.expired(404));

        service.sendTaskReminder(task, "WorkFlow");

        ArgumentCaptor<String> payloadCaptor = ArgumentCaptor.forClass(String.class);
        verify(webPushClient).send(eq(sub), payloadCaptor.capture());
        verify(subscriptionMapper).deleteById(7L);

        JsonNode json = objectMapper.readTree(payloadCaptor.getValue());
        assertEquals(123L, json.get("taskId").asLong());
        assertEquals(1798272000, json.get("scheduleTime").asInt());
        assertEquals("/schedule/123", json.get("url").asText());
        assertEquals("WorkFlow", json.get("planTitle").asText());
    }
}
