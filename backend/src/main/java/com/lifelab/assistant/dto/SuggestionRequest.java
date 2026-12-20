package com.lifelab.assistant.dto;

import com.lifelab.assistant.model.AssistantTask;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * {@code consent} must be true for this one request: the person has seen that this text is sent to the provider. It is
 * never remembered, so it has to be given again each time.
 */
public record SuggestionRequest(
        @NotNull AssistantTask task,
        @NotBlank @Size(max = 20000) String text,
        @AssertTrue(message = "Confirm that you agree to send this text to the assistant provider") boolean consent) {
}
