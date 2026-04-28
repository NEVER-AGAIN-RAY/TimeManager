package com.timeagent.common.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    USER_NOT_FOUND("TA-4041", "未找到用户", HttpStatus.NOT_FOUND),
    TASK_NOT_FOUND("TA-4042", "未找到匹配任务", HttpStatus.NOT_FOUND),
    TASK_STATUS_INVALID("TA-4091", "任务状态不允许当前操作", HttpStatus.CONFLICT),
    REPLAN_FAILED("TA-4092", "任务重排失败", HttpStatus.CONFLICT),
    AI_CALL_TIMEOUT("TA-5301", "AI调用超时", HttpStatus.SERVICE_UNAVAILABLE),
    AI_CALL_CIRCUIT_OPEN("TA-5302", "AI调用熔断中", HttpStatus.SERVICE_UNAVAILABLE),
    AI_CALL_RATE_LIMITED("TA-5303", "AI调用触发限流", HttpStatus.TOO_MANY_REQUESTS),
    AI_CALL_UPSTREAM_FAILED("TA-5304", "AI上游服务异常", HttpStatus.BAD_GATEWAY),
    AI_CALL_DEGRADED("TA-5305", "AI调用已降级", HttpStatus.SERVICE_UNAVAILABLE),
    LEARNING_EMBEDDING_FAILED("TA-5201", "学习链路向量生成失败", HttpStatus.INTERNAL_SERVER_ERROR),
    LEARNING_VECTOR_QUERY_FAILED("TA-5202", "学习链路向量检索失败", HttpStatus.INTERNAL_SERVER_ERROR),
    WECHAT_GATEWAY_UNAVAILABLE("TA-5306", "微信网关暂不可用", HttpStatus.SERVICE_UNAVAILABLE),
    INVALID_COMMAND("TA-4001", "无法识别命令", HttpStatus.BAD_REQUEST),
    INTERNAL_ERROR("TA-5000", "系统内部错误", HttpStatus.INTERNAL_SERVER_ERROR);

    private final String code;
    private final String message;
    private final HttpStatus httpStatus;

    ErrorCode(String code, String message, HttpStatus httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
