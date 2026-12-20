package com.lifelab.assistant.client;

/** The provider was unreachable, refused, or answered with something unusable. Deliberately carries no request or response text. */
public class AssistantProviderException extends RuntimeException {

    public AssistantProviderException(String message) {
        super(message);
    }

    public AssistantProviderException(String message, Throwable cause) {
        super(message, cause);
    }
}
