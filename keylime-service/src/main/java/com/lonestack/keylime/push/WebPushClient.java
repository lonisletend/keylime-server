package com.lonestack.keylime.push;

import com.lonestack.keylime.model.UserPushSubscription;

public interface WebPushClient {

    boolean isEnabled();

    PushSendResult send(UserPushSubscription subscription, String payloadJson);
}
