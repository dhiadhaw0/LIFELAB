package com.lifelab.write.repository;

import com.lifelab.write.entity.Post;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostRepository extends JpaRepository<Post, UUID>, JpaSpecificationExecutor<Post> {

    Optional<Post> findByIdAndAuthorId(UUID id, UUID authorId);

    boolean existsByCoverFileIdAndIdNot(UUID coverFileId, UUID id);

    @Query("""
            select p.kind as kind, p.status as status, count(p) as posts, coalesce(sum(p.wordCount), 0) as words
              from Post p where p.authorId = :authorId group by p.kind, p.status
            """)
    List<StatRow> statsFor(@Param("authorId") UUID authorId);

    interface StatRow {
        com.lifelab.write.model.PostKind getKind();

        com.lifelab.write.model.PostStatus getStatus();

        long getPosts();

        long getWords();
    }

    @Query("""
            select p.id as id, p.title as title, p.subtitle as subtitle, p.publishedAt as publishedAt
              from Post p
             where p.authorId = :owner and p.kind = com.lifelab.write.model.PostKind.ARTICLE
               and p.status = com.lifelab.write.model.PostStatus.PUBLISHED
               and p.publishedAt >= :from and p.publishedAt < :to
             order by p.publishedAt desc, p.id desc
            """)
    List<PublishedRow> publishedBetween(@Param("owner") UUID owner, @Param("from") java.time.Instant from,
            @Param("to") java.time.Instant to, org.springframework.data.domain.Pageable page);

    @Query("""
            select count(p) from Post p
             where p.authorId = :owner and p.kind = com.lifelab.write.model.PostKind.ARTICLE
               and p.status = com.lifelab.write.model.PostStatus.PUBLISHED
               and p.publishedAt >= :from and p.publishedAt < :to
            """)
    long countPublishedBetween(@Param("owner") UUID owner, @Param("from") java.time.Instant from, @Param("to") java.time.Instant to);

    interface PublishedRow {
        UUID getId();

        String getTitle();

        String getSubtitle();

        java.time.Instant getPublishedAt();
    }
}
