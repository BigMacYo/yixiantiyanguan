package com.example.yxtyg.service;

/** Business-level exception converted into a readable API response. */
public class BusinessException extends RuntimeException {

    /**
     * Creates a business exception.
     *
     * @param message readable failure reason
     */
    public BusinessException(String message) {
        super(message);
    }
}
