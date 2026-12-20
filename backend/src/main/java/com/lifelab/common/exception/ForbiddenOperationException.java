package com.lifelab.common.exception;

import org.springframework.http.HttpStatus;

/** Authenticated (or credential-verified) caller is known but not allowed to perform this operation. */
public class ForbiddenOperationException extends ApiException {

    public ForbiddenOperationException(String message) {
        this(ErrorCode.ACCESS_DENIED, message);
    }

    public ForbiddenOperationException(ErrorCode code, String message) {
        super(HttpStatus.FORBIDDEN, code, message);
    }
}
