package com.lifelab.create.dto;

import com.lifelab.create.model.MaterialKind;
import java.math.BigDecimal;
import java.util.UUID;

public record MaterialResponse(UUID id, MaterialKind kind, String name, String quantity, BigDecimal cost, boolean acquired) {
}
