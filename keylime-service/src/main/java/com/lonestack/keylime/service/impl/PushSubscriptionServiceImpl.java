package com.lonestack.keylime.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.config.WebPushProperties;
import com.lonestack.keylime.dto.PushConfigVo;
import com.lonestack.keylime.dto.PushSubscribeRequest;
import com.lonestack.keylime.dto.PushSubscriptionVo;
import com.lonestack.keylime.dto.PushTestRequest;
import com.lonestack.keylime.dto.PushTestResultVo;
import com.lonestack.keylime.dto.PushUnsubscribeRequest;
import com.lonestack.keylime.enums.ErrorEnum;
import com.lonestack.keylime.mapper.UserPushSubscriptionMapper;
import com.lonestack.keylime.model.Task;
import com.lonestack.keylime.model.UserPushSubscription;
import com.lonestack.keylime.push.PushSendResult;
import com.lonestack.keylime.push.WebPushClient;
import com.lonestack.keylime.service.PushSubscriptionService;
import com.lonestack.keylime.tools.BizAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class PushSubscriptionServiceImpl implements PushSubscriptionService {

    private static final int MAX_ENDPOINT_LENGTH = 1024;
    private static final int MAX_DEVICE_NAME_LENGTH = 120;
    private static final String DEFAULT_DEVICE_NAME = "Web Browser";

    private final UserPushSubscriptionMapper subscriptionMapper;
    private final WebPushClient webPushClient;
    private final WebPushProperties properties;
    private final ObjectMapper objectMapper;

    @Override
    public Result<PushConfigVo> getPublicConfig() {
        boolean enabled = webPushClient.isEnabled();
        PushConfigVo config = PushConfigVo.builder()
                .enabled(enabled)
                .publicKey(enabled ? properties.getVapidPublicKey().trim() : "")
                .advanceMinutes(Math.max(1, properties.getAdvanceMinutes()))
                .build();
        return new Result<>(config);
    }

    @Override
    public Result<List<PushSubscriptionVo>> listSubscriptions(Long userId) {
        List<PushSubscriptionVo> list = subscriptionMapper.listByUserId(userId).stream()
                .map(sub -> PushSubscriptionVo.builder()
                        .id(sub.getId())
                        .endpointHash(sub.getEndpointHash())
                        .deviceName(sub.getDeviceName())
                        .ct(sub.getCt())
                        .ut(sub.getUt())
                        .build())
                .toList();
        return new Result<>(list);
    }

    @Override
    public Result<Void> subscribe(Long userId, PushSubscribeRequest request) {
        BizAssert.satisfy(webPushClient.isEnabled(), ErrorEnum.PUSH_NOT_ENABLED);
        BizAssert.satisfy(request != null, ErrorEnum.PUSH_SUBSCRIPTION_INVALID);

        String endpoint = trimToNull(request.getEndpoint());
        String p256dh = trimToNull(request.getP256dh());
        String auth = trimToNull(request.getAuth());

        BizAssert.satisfy(
                endpoint != null
                        && endpoint.startsWith("https://")
                        && endpoint.length() <= MAX_ENDPOINT_LENGTH
                        && p256dh != null
                        && auth != null,
                ErrorEnum.PUSH_SUBSCRIPTION_INVALID
        );

        String deviceName = normalizeDeviceName(request.getDeviceName());
        String endpointHash = sha256Hex(endpoint);

        UserPushSubscription subscription = UserPushSubscription.builder()
                .userId(userId)
                .endpoint(endpoint)
                .endpointHash(endpointHash)
                .p256dh(p256dh)
                .auth(auth)
                .deviceName(deviceName)
                .build();
        subscriptionMapper.upsert(subscription);
        return Result.voidTrue();
    }

    @Override
    public Result<Void> unsubscribe(Long userId, PushUnsubscribeRequest request) {
        BizAssert.satisfy(request != null, ErrorEnum.PUSH_SUBSCRIPTION_INVALID);
        if (request.getId() != null) {
            subscriptionMapper.deleteByIdAndUserId(request.getId(), userId);
            return Result.voidTrue();
        }
        String endpoint = trimToNull(request.getEndpoint());
        if (endpoint != null) {
            subscriptionMapper.deleteByUserIdAndEndpointHash(userId, sha256Hex(endpoint));
            return Result.voidTrue();
        }
        throw ErrorEnum.PUSH_SUBSCRIPTION_INVALID.bizException();
    }

    @Override
    public Result<PushTestResultVo> sendTestNotification(Long userId, PushTestRequest request) {
        BizAssert.satisfy(webPushClient.isEnabled(), ErrorEnum.PUSH_NOT_ENABLED);

        List<UserPushSubscription> targets;
        String endpoint = request != null ? trimToNull(request.getEndpoint()) : null;
        if (endpoint != null) {
            UserPushSubscription single = subscriptionMapper.getByUserIdAndEndpointHash(userId, sha256Hex(endpoint));
            BizAssert.satisfy(single != null, ErrorEnum.PUSH_SUBSCRIPTION_NOT_FOUND);
            targets = List.of(single);
        } else {
            targets = subscriptionMapper.listByUserId(userId);
        }

        int advanceMinutes = Math.max(1, properties.getAdvanceMinutes());
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("title", "Keylime 测试通知");
        payload.put("body", "推送通道已打通，日程开始前 " + advanceMinutes + " 分钟将通过此设备提醒你。");
        payload.put("url", "/schedule");
        payload.put("tag", "keylime-test");

        String payloadJson = toJson(payload);
        int success = 0;
        int removedInvalid = 0;
        for (UserPushSubscription sub : targets) {
            PushSendResult result = webPushClient.send(sub, payloadJson);
            if (result.status() == PushSendResult.Status.SUCCESS) {
                success++;
            } else if (result.status() == PushSendResult.Status.EXPIRED) {
                subscriptionMapper.deleteById(sub.getId());
                removedInvalid++;
            }
        }

        return new Result<>(PushTestResultVo.builder()
                .total(targets.size())
                .success(success)
                .removedInvalid(removedInvalid)
                .build());
    }

    @Override
    public void sendTaskReminder(Task task, String planTitle) {
        if (!webPushClient.isEnabled()) {
            return;
        }
        List<UserPushSubscription> subscriptions = subscriptionMapper.listByUserId(task.getUserId());
        if (subscriptions.isEmpty()) {
            return;
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("title", "日程提醒");
        payload.put("taskId", task.getId());
        payload.put("taskTitle", task.getTitle());
        payload.put("planTitle", planTitle != null ? planTitle : "");
        payload.put("scheduleTime", task.getScheduleTime());
        payload.put("body", "「" + task.getTitle() + "」即将开始");
        payload.put("tag", "keylime-task-" + task.getId() + "-" + task.getScheduleTime());
        payload.put("url", "/schedule/" + task.getId());

        String payloadJson = toJson(payload);
        for (UserPushSubscription sub : subscriptions) {
            try {
                PushSendResult result = webPushClient.send(sub, payloadJson);
                if (result.status() == PushSendResult.Status.EXPIRED) {
                    subscriptionMapper.deleteById(sub.getId());
                    log.info("Removed expired push subscription id={} for userId={}", sub.getId(), task.getUserId());
                }
            } catch (Exception e) {
                log.warn("Failed to deliver reminder taskId={} to subscriptionId={}: {}",
                        task.getId(), sub.getId(), e.getMessage());
            }
        }
    }

    static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }

    private String toJson(Map<String, Object> payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize Web Push payload", e);
        }
    }

    private static String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }

    private static String normalizeDeviceName(String value) {
        String trimmed = trimToNull(value);
        if (trimmed == null) {
            return DEFAULT_DEVICE_NAME;
        }
        return trimmed.length() > MAX_DEVICE_NAME_LENGTH
                ? trimmed.substring(0, MAX_DEVICE_NAME_LENGTH)
                : trimmed;
    }
}
