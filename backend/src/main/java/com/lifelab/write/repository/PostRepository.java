package com.lifelab.write.repository;

import org.springframework.data.domain.Pageable;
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

    @Query("""
            select p.id as id, p.authorId as authorId, p.title as title, p.subtitle as subtitle, p.excerpt as excerpt,
                   p.coverFileId as coverFileId, p.publishedAt as publishedAt
              from Post p
             where p.id = :id and p.kind = com.lifelab.write.model.PostKind.ARTICLE
               and p.status = com.lifelab.write.model.PostStatus.PUBLISHED
            """)
    Optional<PublicRow> publicById(@Param("id") UUID id);

    @Query("""
            select p.id as id, p.authorId as authorId, p.title as title, p.subtitle as subtitle, p.excerpt as excerpt,
                   p.coverFileId as coverFileId, p.publishedAt as publishedAt
              from Post p
             where p.id in :ids and p.kind = com.lifelab.write.model.PostKind.ARTICLE
               and p.status = com.lifelab.write.model.PostStatus.PUBLISHED
            """)
    List<PublicRow> publicByIds(@Param("ids") java.util.Collection<UUID> ids);

    @Query("""
            select p.id as id, p.authorId as authorId, p.title as title, p.subtitle as subtitle, p.excerpt as excerpt,
                   p.coverFileId as coverFileId, p.publishedAt as publishedAt
              from Post p
             where p.authorId in :authors and p.kind = com.lifelab.write.model.PostKind.ARTICLE
               and p.status = com.lifelab.write.model.PostStatus.PUBLISHED
             order by p.publishedAt desc, p.id desc
            """)
    List<PublicRow> publicByAuthors(@Param("authors") java.util.Collection<UUID> authors, org.springframework.data.domain.Pageable page);

    @Query("""
            select count(p) from Post p
             where p.authorId in :authors and p.kind = com.lifelab.write.model.PostKind.ARTICLE
               and p.status = com.lifelab.write.model.PostStatus.PUBLISHED
            """)
    long countPublicByAuthors(@Param("authors") java.util.Collection<UUID> authors);

    interface PublicRow {
        UUID getId();

        UUID getAuthorId();

        String getTitle();

        String getSubtitle();

        String getExcerpt();

        UUID getCoverFileId();

        java.time.Instant getPublishedAt();
    }

    @Query("""
            select p from Post p
             where p.authorId = :owner and (
                   lower(p.title) like :pattern escape '\\' or
                   lower(p.subtitle) like :pattern escape '\\' or
                   lower(p.content) like :pattern escape '\\')
             order by p.updatedAt desc, p.id desc
            """)
    List<Post> searchOwn(@Param("owner") UUID owner, @Param("pattern") String pattern, Pageable pageable);
}
