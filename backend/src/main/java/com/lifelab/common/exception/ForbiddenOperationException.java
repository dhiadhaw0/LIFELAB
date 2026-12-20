package com.lifelab.common.exception;

import org.springframework.http.HttpStatus;

/** Authenticated caller is known but not allowed to perform this operation (e.g. admin-only). */
public class ForbiddenOperationException extends ApiException {

    public ForbiddenOperationException(String message) {
        super(HttpStatus.FORBIDDEN, ErrorCode.ACCESS_DENIED, message);
    }
}
