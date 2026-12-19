package com.estimateai.common.exception;

import java.util.Map;

public class ApiException extends RuntimeException {

    private final String code;
    private final int httpStatus;
    private final Map<String, Object> details;

    public ApiException(String code, String message, int httpStatus) {
        this(code, message, httpStatus, Map.of());
    }

    public ApiException(String code, String message, int httpStatus, Map<String, Object> details) {
        super(message);
        this.code = code;
        this.httpStatus = httpStatus;
        this.details = details == null ? Map.of() : details;
    }

    public String getCode() {
        return code;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    public Map<String, Object> getDetails() {
        return details;
    }

    public static ApiException unauthorized(String message) {
        return new ApiException("UNAUTHORIZED", message, 401);
    }

    public static ApiException forbidden(String message) {
        return new ApiException("FORBIDDEN", message, 403);
    }

    public static ApiException notFound(String resource) {
        return new ApiException("NOT_FOUND", resource + " was not found.", 404);
    }

    public static ApiException conflict(String code, String message) {
        return new ApiException(code, message, 409);
    }

    public static ApiException badRequest(String code, String message) {
        return new ApiException(code, message, 400);
    }
}
