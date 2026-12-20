package com.lifelab.inspire.entity;

import com.lifelab.common.entity.BaseEntity;
import com.lifelab.inspire.model.ChallengeStatus;
import com.lifelab.inspire.model.IdeaArea;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "challenges")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Challenge extends BaseEntity {

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(nullable = false, length = 200, updatable = false)
    private String title;

    @Column(columnDefinition = "text", updatable = false)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(length = 10, updatable = false)
    private IdeaArea area;

    @Column(name = "catalog_key", length = 40, updatable = false)
    private String catalogKey;

    @Column(name = "total_days", nullable = false, updatable = false)
    private short totalDays;

    @Column(name = "start_date", nullable = false, updatable = false)
    private LocalDate startDate;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ChallengeStatus status = ChallengeStatus.ACTIVE;

    @Setter
    @Column(name = "completed_on")
    private LocalDate completedOn;

    @Version
    private long version;

    public Challenge(UUID ownerId, String title, String description, IdeaArea area, String catalogKey, int totalDays, LocalDate startDate) {
        this.ownerId = ownerId;
        this.title = title;
        this.description = description;
        this.area = area;
        this.catalogKey = catalogKey;
        this.totalDays = (short) totalDays;
        this.startDate = startDate;
    }
}
