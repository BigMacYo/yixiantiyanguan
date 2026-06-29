package com.example.yxtyg.dto;

import lombok.Data;

/** Standard JSON envelope returned by every API. */
@Data
public class ApiResponse<T> {
    private boolean success;
    private String message;
    private T data;

    /**
     * Creates a successful response.
     *
     * @param data response payload
     * @param <T> payload type
     * @return response envelope
     */
    public static <T> ApiResponse<T> ok(T data) {
        ApiResponse<T> response = new ApiResponse<>();
        response.success = true;
        response.message = "OK";
        response.data = data;
        return response;
    }

    /**
     * Creates a failed response.
     *
     * @param message failure reason
     * @return response envelope
     */
    public static ApiResponse<Void> fail(String message) {
        ApiResponse<Void> response = new ApiResponse<>();
        response.success = false;
        response.message = message;
        return response;
    }
}
