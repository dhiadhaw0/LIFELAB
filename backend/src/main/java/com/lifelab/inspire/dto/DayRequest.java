package com.lifelab.inspire.dto;

import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** {@code today}: the caller's own calendar day. {@code note}: a few words about what was done (optional). */
public record DayRequest(@Size(max = 500) String note, LocalDate today) {
}
