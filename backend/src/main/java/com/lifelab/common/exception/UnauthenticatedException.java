package com.lifelab.common.exception;

import org.springframework.http.HttpStatus;

/** 401: the caller could not be authenticated (bad credentials, invalid or expired token). */
public class UnauthenticatedException extends ApiException {

    public UnauthenticatedException(String message) {
        this(ErrorCode.UNAUTHENTICATED, message);
    }

    public UnauthenticatedException(ErrorCode code, String message) {
        super(HttpStatus.UNAUTHORIZED, code, message);
    }
}
