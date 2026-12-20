package com.lifelab.common.exception;

import org.springframework.http.HttpStatus;

/**
 * 400 with a specific machine-readable code. Used where a 401 would be wrong because the caller IS
 * authenticated (e.g. a wrong "current password"), and a 401 would make the client discard the session.
 */
public class BadRequestException extends ApiException {

    public BadRequestException(ErrorCode code, String message) {
        super(HttpStatus.BAD_REQUEST, code, message);
    }
}
