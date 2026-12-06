package com.zerok.echo.common.web.handler;

import com.zerok.echo.common.core.exception.BizException;
import com.zerok.echo.common.core.exception.ErrorCode;
import com.zerok.echo.common.core.result.Result;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** 将应用异常映射到共享响应包装结构。 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(BizException.class)
    public ResponseEntity<Result<Void>> handleBizException(BizException exception,HttpServletRequest request) {
        ErrorCode errorCode = exception.getErrorCode();

        log.warn("biz_error errorCode={} uri={} ",
                errorCode.getCode(), request.getRequestURI());

        return ResponseEntity.status(errorCode.getHttpStatus())
                .body(Result.failure(errorCode.getCode(), exception.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> handleUnexpectedException(Exception exception, HttpServletRequest request) {
        log.error("unhandled_error uri={} ", request.getRequestURI(), exception);
        ErrorCode errorCode = ErrorCode.INTERNAL_ERROR;
        return ResponseEntity.status(errorCode.getHttpStatus())
                .body(Result.failure(errorCode));
    }
}
