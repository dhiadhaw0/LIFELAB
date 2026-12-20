package com.lifelab.write.entity;

import com.lifelab.common.entity.BaseEntity;
import com.lifelab.write.model.PostKind;
import com.lifelab.write.model.PostStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(name = "posts")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Post extends BaseEntity {

    /** Plain id (no JPA relation) so the write module never reaches into the user module's entities. */
    @Column(name = "author_id", nullable = false, updatable = false)
    private UUID authorId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 10)
    private PostKind kind;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private PostStatus status = PostStatus.DRAFT;

    @Setter
    @Column(nullable = false, length = 200)
    private String title = "";

    @Setter
    @Column(length = 300)
    private String subtitle;

    @Setter
    @Column(nullable = false, columnDefinition = "text")
    private String content = "";

    @Setter
    @Column(nullable = false, length = 300)
    private String excerpt = "";

    @Setter
    @Column(name = "word_count", nullable = false)
    private int wordCount;

    @Setter
    @Column(name = "category_id")
    private Short categoryId;

    @Setter
    @Column(name = "cover_file_id")
    private UUID coverFileId;

    @Setter
    @Column(name = "published_at")
    private Instant publishedAt;

    /** Optimistic lock: two tabs (or an autosave racing a manual save) can never silently overwrite each other. */
    @Version
    private long version;

    @ManyToMany
    @JoinTable(name = "post_tags", joinColumns = @JoinColumn(name = "post_id"), inverseJoinColumns = @JoinColumn(name = "tag_id"))
    @BatchSize(size = 50)
    private Set<Tag> tags = new HashSet<>();

    public Post(UUID authorId, PostKind kind) {
        this.authorId = authorId;
        this.kind = kind;
    }

    public void replaceTags(Set<Tag> newTags) {
        tags.clear();
        tags.addAll(newTags);
    }
}
