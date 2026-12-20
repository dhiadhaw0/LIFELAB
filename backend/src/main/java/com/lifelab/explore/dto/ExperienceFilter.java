package com.lifelab.explore.dto;

import com.lifelab.explore.model.ExperienceKind;
import com.lifelab.explore.model.ExperienceStatus;
import com.lifelab.explore.model.Visibility;

public record ExperienceFilter(ExperienceStatus status, ExperienceKind kind, String category, Boolean favorite,
        Visibility visibility, String query) {
}
