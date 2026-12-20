package com.lifelab.create.entity;

import com.lifelab.common.entity.BaseEntity;
import com.lifelab.create.model.Difficulty;
import com.lifelab.create.model.ProjectStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "projects")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Project extends BaseEntity {

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Setter
    @Column(nullable = false, length = 200)
    private String title;

    @Setter
    @Column(columnDefinition = "text")
    private String description;

    @Setter
    @Column(length = 60)
    private String category;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 11)
    private ProjectStatus status = ProjectStatus.PLANNED;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(length = 12)
    private Difficulty difficulty;

    @Setter
    @Column(name = "progress_percent", nullable = false)
    private short progressPercent;

    @Setter
    @Column(name = "start_date")
    private LocalDate startDate;

    @Setter
    @Column(name = "target_date")
    private LocalDate targetDate;

    @Setter
    @Column(name = "completed_on")
    private LocalDate completedOn;

    @Setter
    @Column(name = "estimated_budget", precision = 10, scale = 2)
    private BigDecimal estimatedBudget;

    @Setter
    @Column(name = "budget_currency", nullable = false, length = 3)
    private String budgetCurrency = "EUR";

    @Setter
    @Column(columnDefinition = "text")
    private String notes;

    @Setter
    @Column(name = "final_result", columnDefinition = "text")
    private String finalResult;

    @Setter
    @Column(name = "cover_file_id")
    private UUID coverFileId;

    @Version
    private long version;

    public Project(UUID ownerId, String title) {
        this.ownerId = ownerId;
        this.title = title;
    }
}
