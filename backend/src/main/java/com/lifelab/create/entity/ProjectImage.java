package com.lifelab.create.entity;

import com.lifelab.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "project_images")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProjectImage extends BaseEntity {

    @Column(name = "project_id", nullable = false, updatable = false)
    private UUID projectId;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(name = "file_id", nullable = false, updatable = false)
    private UUID fileId;

    @Setter
    @Column(name = "step_id")
    private UUID stepId;

    @Setter
    @Column(length = 200)
    private String caption;

    @Setter
    @Column(name = "is_final", nullable = false)
    private boolean finalPhoto;

    public ProjectImage(UUID projectId, UUID ownerId, UUID fileId) {
        this.projectId = projectId;
        this.ownerId = ownerId;
        this.fileId = fileId;
    }
}
