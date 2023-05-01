package com.lonestack.keylime.common;

import java.io.Serializable;

public class Result<T> implements Serializable {

    private Boolean status;

    private Integer code;

    private String message;

    private T data;

    public Result() {
    }

    public Result(T data) {
        this.status = true;
        this.code = 0;
        this.data = data;
    }

    public Result(Integer code, String message) {
        this.status = false;
        this.code = code;
        this.message = message;
    }

    public Boolean getStatus() {
        return status;
    }

    public void setStatus(Boolean status) {
        this.status = status;
    }

    public Integer getCode() {
        return code;
    }

    public void setCode(Integer code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }

    public static Result<Void> voidTrue() {
        Result<Void> result = new Result<>();
        result.setStatus(true);
        result.setCode(0);
        return result;
    }
}
