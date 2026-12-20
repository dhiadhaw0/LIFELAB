package com.lifelab.assistant.service;

import com.lifelab.common.exception.ApiException;
import com.lifelab.common.exception.ErrorCode;
import org.springframework.http.HttpStatus;

/** The assistant is switched off or has no key. A normal state, not a fault. */
public class AssistantUnavailableException extends ApiException {

    public AssistantUnavailableException() {
        super(HttpStatus.SERVICE_UNAVAILABLE, ErrorCode.ASSISTANT_UNAVAILABLE, "The assistant is not available right now");
    }
}
