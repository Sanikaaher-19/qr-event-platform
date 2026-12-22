package com.example.eventflow_backend.exception;

public record ApiResponse<T>(
        T data,
        ErrorResponse error,
        String requestId
) {
    public static <T> ApiResponse<T> success(T data, String requestId) {
        return new ApiResponse<>(data, null, requestId);
    }

    public static ApiResponse<Void> failure(ErrorResponse error, String requestId) {
        return new ApiResponse<>(null, error, requestId);
    }
}
