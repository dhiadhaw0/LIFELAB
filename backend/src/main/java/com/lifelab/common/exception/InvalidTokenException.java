package com.lifelab.common.exception;

import org.springframework.http.HttpStatus;

/** 400: a one-time token (e-mail verification, password reset) is unknown, used or expired. */
public class InvalidTokenException extends ApiException {

    public InvalidTokenException() {
        super(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_TOKEN, "This link is invalid or has expired");
    }
}
