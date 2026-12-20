package com.lifelab.grow.dto;

import java.time.LocalDate;

/** The day the habit was done; absent means today. */
public record HabitLogRequest(LocalDate date) {
}
