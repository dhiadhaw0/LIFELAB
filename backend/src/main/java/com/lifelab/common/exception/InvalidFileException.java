package com.lifelab.common.exception;

import org.springframework.http.HttpStatus;

/** 400: the upload is empty, corrupt, mislabelled or otherwise not an acceptable file. */
public class InvalidFileException extends ApiException {

    public InvalidFileException(String message) {
        super(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_FILE, message);
    }
}
