package com.lifelab.read.entity;

import com.lifelab.common.entity.BaseEntity;
import com.lifelab.read.model.BookStatus;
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
@Table(name = "books")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Book extends BaseEntity {

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Setter
    @Column(nullable = false, length = 200)
    private String title;

    @Setter
    @Column(length = 200)
    private String author;

    @Setter
    @Column(length = 60)
    private String category;

    @Setter
    @Column(name = "total_pages")
    private Integer totalPages;

    @Setter
    @Column(name = "current_page", nullable = false)
    private int currentPage;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private BookStatus status = BookStatus.PLANNED;

    @Setter
    private Short rating;

    @Setter
    @Column(columnDefinition = "text")
    private String review;

    @Setter
    @Column(name = "started_on")
    private LocalDate startedOn;

    @Setter
    @Column(name = "finished_on")
    private LocalDate finishedOn;

    @Setter
    @Column(name = "cover_file_id")
    private UUID coverFileId;

    @Version
    private long version;

    public Book(UUID ownerId, String title) {
        this.ownerId = ownerId;
        this.title = title;
    }
}
