package com.lifelab.grow.dto;

import java.time.LocalDate;

public record MoodResponse(LocalDate date, int mood, Integer energy, String note) {
}
