package com.lifelab.common.exception;

import org.springframework.http.HttpStatus;

/** A well-formed request that violates a domain rule (e.g. progress above page count). */
public class BusinessRuleException extends ApiException {

    public BusinessRuleException(String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, ErrorCode.BUSINESS_RULE_VIOLATION, message);
    }
}
