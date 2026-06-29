package com.example.yxtyg.controller;

import com.example.yxtyg.dto.ApiResponse;
import com.example.yxtyg.service.BusinessException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Converts server exceptions into the API envelope expected by the frontend. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Handles business validation failures.
     *
     * @param exception business exception
     * @return API failure response
     */
    @ExceptionHandler({BusinessException.class, IllegalArgumentException.class})
    public ApiResponse<Void> handleBusinessException(RuntimeException exception) {
        return ApiResponse.fail(exception.getMessage());
    }

    /**
     * Handles unexpected system failures.
     *
     * @param exception system exception
     * @return API failure response
     */
    @ExceptionHandler(Exception.class)
    public ApiResponse<Void> handleSystemException(Exception exception) {
        return ApiResponse.fail("系统异常：" + exception.getMessage());
    }
}
