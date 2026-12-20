package com.lifelab.inspire.dto;

import com.lifelab.inspire.model.ChallengeStatus;
import com.lifelab.inspire.model.IdeaArea;
import java.time.LocalDate;
import java.util.UUID;

public record ChallengeSummary(
        UUID id,
        String title,
        IdeaArea area,
        ChallengeStatus status,
        int totalDays,
        long doneDays,
        LocalDate startDate,
        LocalDate completedOn) {
}
