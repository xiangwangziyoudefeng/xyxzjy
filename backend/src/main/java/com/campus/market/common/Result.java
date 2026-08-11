package com.campus.market.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.slf4j.MDC;

import java.time.Instant;

/** Enterprise-wide REST result contract. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Result<T> {
    private final int code;
    private final String message;
    private final T data;
    private final Instant timestamp;
    private final String requestId;

    protected Result(int code, String message, T data, Instant timestamp, String requestId) {
        this.code = code; this.message = message; this.data = data;
        this.timestamp = timestamp; this.requestId = requestId;
    }

    public static <T> Result<T> success(T data) { return of(200, "操作成功", data); }
    public static <T> Result<T> success(String message, T data) { return of(200, message, data); }
    public static <T> Result<T> created(String message, T data) { return of(201, message, data); }
    public static Result<Void> failure(int code, String message) { return of(code, message, null); }
    public static <T> Result<T> of(int code, String message, T data) {
        return new Result<>(code, message, data, Instant.now(), MDC.get("requestId"));
    }
    public int getCode(){return code;} public String getMessage(){return message;} public T getData(){return data;}
    public Instant getTimestamp(){return timestamp;} public String getRequestId(){return requestId;}
}
