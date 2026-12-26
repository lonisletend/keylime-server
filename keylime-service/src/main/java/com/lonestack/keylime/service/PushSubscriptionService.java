package com.lonestack.keylime.service;

import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.dto.PushConfigVo;
import com.lonestack.keylime.dto.PushSubscribeRequest;
import com.lonestack.keylime.dto.PushSubscriptionVo;
import com.lonestack.keylime.dto.PushTestRequest;
import com.lonestack.keylime.dto.PushTestResultVo;
import com.lonestack.keylime.dto.PushUnsubscribeRequest;
import com.lonestack.keylime.model.Task;

import java.util.List;

public interface PushSubscriptionService {

    Result<PushConfigVo> getPublicConfig();

    Result<List<PushSubscriptionVo>> listSubscriptions(Long userId);

    Result<Void> subscribe(Long userId, PushSubscribeRequest request);

    Result<Void> unsubscribe(Long userId, PushUnsubscribeRequest request);

    Result<PushTestResultVo> sendTestNotification(Long userId, PushTestRequest request);

    void sendTaskReminder(Task task, String planTitle);
}
