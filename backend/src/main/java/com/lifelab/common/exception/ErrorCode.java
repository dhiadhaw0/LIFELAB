package com.lifelab.common.exception;

/** Machine-readable error codes returned to API clients in the {@code code} property. */
public enum ErrorCode {
    VALIDATION_FAILED,
    BAD_REQUEST,
    UNAUTHENTICATED,
    INVALID_CREDENTIALS,
    EMAIL_NOT_VERIFIED,
    ACCOUNT_DISABLED,
    INVALID_TOKEN,
    INVALID_CURRENT_PASSWORD,
    INVALID_FILE,
    ACCESS_DENIED,
    NOT_FOUND,
    CONFLICT,
    BUSINESS_RULE_VIOLATION,
    TOO_MANY_REQUESTS,
    PAYLOAD_TOO_LARGE,
    UNSUPPORTED_MEDIA_TYPE,
    INTERNAL_ERROR
}
