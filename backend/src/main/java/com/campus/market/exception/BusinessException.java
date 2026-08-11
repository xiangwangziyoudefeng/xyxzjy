package com.campus.market.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Exception for expected business rule violations.
 */
@Getter
public class BusinessException extends RuntimeException {

    private final HttpStatus status;

    public BusinessException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }
}

