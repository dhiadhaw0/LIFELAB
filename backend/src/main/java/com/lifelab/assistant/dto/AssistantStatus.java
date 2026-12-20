package com.lifelab.assistant.dto;

import com.lifelab.assistant.model.AssistantTask;
import java.util.List;

/** What the page needs to be honest with the person: whether it works, who would receive their text, and how much is left today. */
public record AssistantStatus(boolean available, String provider, int maxInputChars, int dailyLimit, int usedToday, List<AssistantTask> tasks) {
}
