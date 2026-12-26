package com.lonestack.keylime.push;

public record PushSendResult(Status status, int statusCode, String message) {

    public enum Status {
        SUCCESS,
        EXPIRED,
        FAILED
    }

    public static PushSendResult success(int statusCode) {
        return new PushSendResult(Status.SUCCESS, statusCode, "OK");
    }

    public static PushSendResult expired(int statusCode) {
        return new PushSendResult(Status.EXPIRED, statusCode, "Subscription expired");
    }

    public static PushSendResult failed(int statusCode, String message) {
        return new PushSendResult(Status.FAILED, statusCode, message);
    }
}
