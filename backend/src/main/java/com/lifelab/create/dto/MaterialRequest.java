package com.lifelab.create.dto;

import com.lifelab.create.model.MaterialKind;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** {@code acquired} is optional: absent means "unchanged" (false on create). */
public record MaterialRequest(
        @NotNull MaterialKind kind,
        @NotBlank @Size(max = 120) String name,
        @Size(max = 60) String quantity,
        @DecimalMin("0") @DecimalMax("99999999.99") BigDecimal cost,
        Boolean acquired) {
}
