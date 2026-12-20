package com.lifelab.common.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Base type for expected, client-facing failures. Mapped to RFC 9457 problem details. */
@Getter
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final ErrorCode code;

    protected ApiException(HttpStatus status, ErrorCode code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }
}
