package com.lifelab.inspire.entity;

import com.lifelab.common.entity.BaseEntity;
import com.lifelab.inspire.model.IdeaArea;
import com.lifelab.inspire.model.IdeaStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "ideas")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Idea extends BaseEntity {

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Setter
    @Column(nullable = false, length = 200)
    private String title;

    @Setter
    @Column(columnDefinition = "text")
    private String note;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private IdeaArea area;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private IdeaStatus status = IdeaStatus.NEW;

    @Setter
    @Column(nullable = false)
    private boolean pinned;

    @Version
    private long version;

    public Idea(UUID ownerId, String title) {
        this.ownerId = ownerId;
        this.title = title;
    }
}
