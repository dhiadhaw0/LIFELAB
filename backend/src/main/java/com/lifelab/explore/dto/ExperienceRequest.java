package com.lifelab.explore.dto;

import com.lifelab.explore.model.ExperienceKind;
import com.lifelab.explore.model.ExperienceStatus;
import com.lifelab.explore.model.Visibility;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Used for both create and update (a full replacement: optional text, dates, coordinates and rating that are absent are
 * cleared). {@code version} is required on update. Absent {@code kind}, {@code status}, {@code visibility} and
 * {@code favorite} mean the defaults on create (a place on the wishlist, private, not a favourite) and "unchanged" on
 * update. A rating only applies to an experience that has been lived (status DONE) and is dropped otherwise.
 */
public record ExperienceRequest(
        @NotBlank @Size(max = 200) String title,
        ExperienceKind kind,
        ExperienceStatus status,
        @Size(max = 20_000) String description,
        @Size(max = 5_000) String tips,
        @Size(max = 200) String location,
        @Size(max = 60) String category,
        @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
        @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude,
        LocalDate startDate,
        LocalDate endDate,
        @Min(1) @Max(5) Integer rating,
        Boolean favorite,
        Visibility visibility,
        Long version) {
}
