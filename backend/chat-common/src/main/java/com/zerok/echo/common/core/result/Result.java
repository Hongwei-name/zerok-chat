package com.zerok.echo.common.core.result;

import com.zerok.echo.common.core.exception.ErrorCode;

/** 各服务模块共享的标准 API 响应包装结构。 */
public record Result<T>(boolean success, String code, String message, T data) {
    public static <T> Result<T> success(T data) {
        return new Result<>(true, ErrorCode.SUCCESS.getCode(), ErrorCode.SUCCESS.getMessage(), data);
    }

    public static Result<Void> ok() {
        return success(null);
    }

    public static <T> Result<T> failure(ErrorCode errorCode) {
        return new Result<>(false, errorCode.getCode(), errorCode.getMessage(), null);
    }

    public static <T> Result<T> failure(String code, String message) {
        return new Result<>(false, code, message, null);
    }
}
