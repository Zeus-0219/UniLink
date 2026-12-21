package com.unilink.common;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 统一接口响应格式：{ code, message, data }
 * code = 0 表示成功，非 0 表示业务错误
 */
@Data
@AllArgsConstructor
public class ApiResponse<T> {

    private int code;
    private String message;
    private T data;

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(0, "success", data);
    }

    public static ApiResponse<Void> ok() {
        return new ApiResponse<>(0, "success", null);
    }

    public static <T> ApiResponse<T> error(String message) {
        return new ApiResponse<>(1, message, null);
    }
}
