package com.timeagent.common.exception;

import com.timeagent.common.web.ApiResponse;
import com.timeagent.common.observability.BusinessMetricsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @Autowired(required = false)
    private BusinessMetricsService businessMetricsService;

    @ExceptionHandler(BizException.class)
    public ResponseEntity<ApiResponse<Void>> handleBizException(BizException ex) {
        ErrorCode errorCode = ex.getErrorCode();
        if (businessMetricsService != null) {
            businessMetricsService.recordErrorCode(
                    errorCode.getCode(),
                    String.valueOf(errorCode.getHttpStatus().value()));
        }
        return ResponseEntity.status(errorCode.getHttpStatus())
                .body(ApiResponse.fail(errorCode.getCode(), ex.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleException(Exception ex) {
        log.error("Unhandled exception", ex);
        if (businessMetricsService != null) {
            businessMetricsService.recordErrorCode(
                    ErrorCode.INTERNAL_ERROR.getCode(),
                    String.valueOf(ErrorCode.INTERNAL_ERROR.getHttpStatus().value()));
        }
        return ResponseEntity.status(ErrorCode.INTERNAL_ERROR.getHttpStatus())
                .body(ApiResponse.fail(ErrorCode.INTERNAL_ERROR.getCode(), ErrorCode.INTERNAL_ERROR.getMessage()));
    }
}
