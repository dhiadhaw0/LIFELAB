package com.lifelab.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Also used instead of 403 when a caller asks for another user's private resource,
 * so the API never confirms that the resource exists.
 */
public class ResourceNotFoundException extends ApiException {

    public ResourceNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, message);
    }

    public static ResourceNotFoundException of(String resource) {
        return new ResourceNotFoundException(resource + " not found");
    }
}
