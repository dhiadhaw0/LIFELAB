package com.lifelab.assistant.service;

import com.lifelab.common.exception.ApiException;
import com.lifelab.common.exception.ErrorCode;
import org.springframework.http.HttpStatus;

/** The provider could not answer. The message is generic on purpose; nothing of the request is repeated. */
public class AssistantFailedException extends ApiException {

    public AssistantFailedException() {
        super(HttpStatus.BAD_GATEWAY, ErrorCode.ASSISTANT_FAILED, "The assistant could not answer. This did not use up your daily allowance, please try again later");
    }
}
