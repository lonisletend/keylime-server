package com.lonestack.keylime.controller;

import com.lonestack.keylime.auth.AuthenticationService;
import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.dto.PushConfigVo;
import com.lonestack.keylime.dto.PushSubscribeRequest;
import com.lonestack.keylime.dto.PushSubscriptionVo;
import com.lonestack.keylime.dto.PushTestRequest;
import com.lonestack.keylime.dto.PushTestResultVo;
import com.lonestack.keylime.dto.PushUnsubscribeRequest;
import com.lonestack.keylime.model.User;
import com.lonestack.keylime.service.PushSubscriptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/push")
@RequiredArgsConstructor
public class PushController {

    private final AuthenticationService authenticationService;
    private final PushSubscriptionService pushSubscriptionService;

    @GetMapping("/vapid-public-key")
    public Result<PushConfigVo> getPublicConfig() {
        return pushSubscriptionService.getPublicConfig();
    }

    @GetMapping("/subscriptions")
    public Result<List<PushSubscriptionVo>> listSubscriptions() {
        User user = authenticationService.getAuthedUserInfo();
        return pushSubscriptionService.listSubscriptions(user.getId());
    }

    @PostMapping("/subscribe")
    public Result<Void> subscribe(@RequestBody PushSubscribeRequest request) {
        User user = authenticationService.getAuthedUserInfo();
        return pushSubscriptionService.subscribe(user.getId(), request);
    }

    @PostMapping("/unsubscribe")
    public Result<Void> unsubscribe(@RequestBody PushUnsubscribeRequest request) {
        User user = authenticationService.getAuthedUserInfo();
        return pushSubscriptionService.unsubscribe(user.getId(), request);
    }

    @PostMapping("/test")
    public Result<PushTestResultVo> sendTest(@RequestBody(required = false) PushTestRequest request) {
        User user = authenticationService.getAuthedUserInfo();
        return pushSubscriptionService.sendTestNotification(user.getId(), request);
    }
}
