package com.hetanshi.splitwise.common.exception;

import org.springframework.http.HttpStatus;

/** The split values of an expense don't add up or are otherwise invalid. */
public class InvalidSplitException extends ApiException {

    public InvalidSplitException(String message) {
        super(HttpStatus.BAD_REQUEST, "INVALID_SPLIT", message);
    }
}
