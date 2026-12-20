package com.lifelab.inspire.dto;

import com.lifelab.inspire.model.IdeaArea;
import java.util.List;

public record CatalogEntryResponse(String key, String title, String description, IdeaArea area, int totalDays, List<String> prompts) {
}
