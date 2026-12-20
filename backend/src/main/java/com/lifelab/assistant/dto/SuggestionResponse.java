package com.lifelab.assistant.dto;

import com.lifelab.assistant.model.AssistantTask;

/** Plain text, to be shown as text (never as HTML). It is not stored anywhere. */
public record SuggestionResponse(AssistantTask task, String reply, int usedToday, int dailyLimit) {
}
