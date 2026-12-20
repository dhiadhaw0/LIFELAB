package com.lifelab.assistant.client;

/** The one thing the assistant needs from a language model: a reply to a system instruction and some material. */
public interface AssistantClient {

    /** @throws AssistantProviderException when the provider cannot answer. The message never contains the person's text. */
    String complete(String system, String userMessage);
}
