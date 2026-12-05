package com.zerok.echo.common.core.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** 稳定的错误标识及其 HTTP 状态映射。 */
@Getter
public enum ErrorCode {
    SUCCESS("0", "Success", HttpStatus.OK),
    BAD_REQUEST("400", "Bad request", HttpStatus.BAD_REQUEST),
    UNAUTHORIZED("401", "Unauthorized", HttpStatus.UNAUTHORIZED),
    FORBIDDEN("403", "Forbidden", HttpStatus.FORBIDDEN),
    NOT_FOUND("404", "Not found", HttpStatus.NOT_FOUND),
    INTERNAL_ERROR("500", "Internal server error", HttpStatus.INTERNAL_SERVER_ERROR);

    private final String code;
    private final String message;
    private final HttpStatus httpStatus;

    ErrorCode(String code, String message, HttpStatus httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }
}
