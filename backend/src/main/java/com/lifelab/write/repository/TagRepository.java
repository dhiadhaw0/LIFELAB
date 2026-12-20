package com.lifelab.write.repository;

import com.lifelab.write.entity.Tag;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TagRepository extends JpaRepository<Tag, UUID> {

    List<Tag> findAllByNameIn(Collection<String> names);

    Optional<Tag> findByName(String name);

    /** Race-free create: two requests adding the same new tag at once cannot fail on the unique constraint. */
    @Modifying
    @Query(value = "INSERT INTO tags (id, name) VALUES (:id, :name) ON CONFLICT (name) DO NOTHING", nativeQuery = true)
    int insertIfAbsent(@Param("id") UUID id, @Param("name") String name);

    /** The caller's own tags with how many of their posts use each. Never reveals other users' tags. */
    @Query(value = """
            SELECT t.name AS name, COUNT(*) AS uses
              FROM tags t
              JOIN post_tags pt ON pt.tag_id = t.id
              JOIN posts p ON p.id = pt.post_id
             WHERE p.author_id = :authorId
             GROUP BY t.name
             ORDER BY COUNT(*) DESC, t.name
            """, nativeQuery = true)
    List<TagUse> findTagUsesByAuthor(@Param("authorId") UUID authorId);

    interface TagUse {
        String getName();

        long getUses();
    }
}
