package com.lifelab.explore.entity;

import com.lifelab.common.entity.BaseEntity;
import com.lifelab.explore.model.ExperienceKind;
import com.lifelab.explore.model.ExperienceStatus;
import com.lifelab.explore.model.Visibility;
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
@Table(name = "experiences")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Experience extends BaseEntity {

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Setter
    @Column(nullable = false, length = 200)
    private String title;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 8)
    private ExperienceKind kind = ExperienceKind.PLACE;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 8)
    private ExperienceStatus status = ExperienceStatus.WISHLIST;

    @Setter
    @Column(columnDefinition = "text")
    private String description;

    @Setter
    @Column(columnDefinition = "text")
    private String tips;

    @Setter
    @Column(length = 200)
    private String location;

    @Setter
    @Column(length = 60)
    private String category;

    @Setter
    @Column(precision = 9, scale = 6)
    private BigDecimal latitude;

    @Setter
    @Column(precision = 9, scale = 6)
    private BigDecimal longitude;

    @Setter
    @Column(name = "start_date")
    private LocalDate startDate;

    @Setter
    @Column(name = "end_date")
    private LocalDate endDate;

    @Setter
    private Short rating;

    @Setter
    @Column(nullable = false)
    private boolean favorite;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 7)
    private Visibility visibility = Visibility.PRIVATE;

    @Version
    private long version;

    public Experience(UUID ownerId, String title) {
        this.ownerId = ownerId;
        this.title = title;
    }
}
