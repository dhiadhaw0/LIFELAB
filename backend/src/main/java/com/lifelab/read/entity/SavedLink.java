package com.lifelab.read.entity;

import com.lifelab.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "saved_links")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SavedLink extends BaseEntity {

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(nullable = false, updatable = false, length = 2048)
    private String url;

    @Setter
    @Column(nullable = false, length = 200)
    private String title;

    @Setter
    @Column(length = 1000)
    private String note;

    @Setter
    @Column(name = "is_read", nullable = false)
    private boolean read;

    @Setter
    @Column(name = "read_at")
    private Instant readAt;

    public SavedLink(UUID ownerId, String url, String title) {
        this.ownerId = ownerId;
        this.url = url;
        this.title = title;
    }
}
