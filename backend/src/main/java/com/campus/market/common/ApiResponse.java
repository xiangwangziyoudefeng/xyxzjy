package com.campus.market.common;

import org.slf4j.MDC;
import java.time.Instant;

/**
 * Backward-compatible name for the enterprise {@link Result} contract.
 * Existing API signatures stay source-compatible while all responses share Result<T>.
 */
public final class ApiResponse<T> extends Result<T> {
    private ApiResponse(int code, String message, T data) {
        super(code, message, data, Instant.now(), MDC.get("requestId"));
    }
    public static <T> ApiResponse<T> success(T data){return new ApiResponse<>(200,"操作成功",data);}
    public static <T> ApiResponse<T> success(String message,T data){return new ApiResponse<>(200,message,data);}
    public static <T> ApiResponse<T> created(String message,T data){return new ApiResponse<>(201,message,data);}
    public static ApiResponse<Void> failure(int code,String message){return new ApiResponse<>(code,message,null);}
}
