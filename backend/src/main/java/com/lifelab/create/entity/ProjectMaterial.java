package com.lifelab.create.entity;

import com.lifelab.common.entity.BaseEntity;
import com.lifelab.create.model.MaterialKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "project_materials")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProjectMaterial extends BaseEntity {

    @Column(name = "project_id", nullable = false, updatable = false)
    private UUID projectId;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 8)
    private MaterialKind kind;

    @Setter
    @Column(nullable = false, length = 120)
    private String name;

    @Setter
    @Column(length = 60)
    private String quantity;

    @Setter
    @Column(precision = 10, scale = 2)
    private BigDecimal cost;

    @Setter
    @Column(nullable = false)
    private boolean acquired;

    public ProjectMaterial(UUID projectId, UUID ownerId, MaterialKind kind, String name) {
        this.projectId = projectId;
        this.ownerId = ownerId;
        this.kind = kind;
        this.name = name;
    }
}
