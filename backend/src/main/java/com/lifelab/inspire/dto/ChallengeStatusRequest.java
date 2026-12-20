package com.lifelab.inspire.dto;

import com.lifelab.inspire.model.ChallengeStatus;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/** Only ACTIVE (pick it up again) and LET_GO can be asked for; COMPLETED comes from doing every day. */
public record ChallengeStatusRequest(@NotNull ChallengeStatus status, LocalDate today) {
}
