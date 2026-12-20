package com.lifelab.create.dto;

import com.lifelab.create.model.Difficulty;
import com.lifelab.create.model.ProjectStatus;

public record ProjectFilter(ProjectStatus status, String category, Difficulty difficulty, String query) {
}
