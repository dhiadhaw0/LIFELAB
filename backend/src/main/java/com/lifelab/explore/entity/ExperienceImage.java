package com.lifelab.explore.entity;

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
@Table(name = "experience_images")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExperienceImage extends BaseEntity {

    @Column(name = "experience_id", nullable = false, updatable = false)
    private UUID experienceId;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(name = "file_id", nullable = false, updatable = false)
    private UUID fileId;

    @Setter
    @Column(length = 200)
    private String caption;

    @Setter
    @Column(name = "is_cover", nullable = false)
    private boolean cover;

    public ExperienceImage(UUID experienceId, UUID ownerId, UUID fileId) {
        this.experienceId = experienceId;
        this.ownerId = ownerId;
        this.fileId = fileId;
    }
}
