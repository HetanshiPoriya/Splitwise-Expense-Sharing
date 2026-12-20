package com.hetanshi.splitwise.common.exception;

import org.springframework.http.HttpStatus;

/** The request clashes with existing data, e.g. an email that is already registered. */
public class ConflictException extends ApiException {

    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, "CONFLICT", message);
    }
}
