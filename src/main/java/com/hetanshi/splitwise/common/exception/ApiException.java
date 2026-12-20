package com.hetanshi.splitwise.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Base class for errors we throw on purpose. Each subclass knows its HTTP status
 * and a short machine-readable code, so one handler can turn any of them into JSON.
 */
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    protected ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }
}
