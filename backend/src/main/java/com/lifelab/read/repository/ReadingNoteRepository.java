package com.lifelab.read.repository;

import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Pageable;
import com.lifelab.read.entity.ReadingNote;
import com.lifelab.read.model.NoteType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReadingNoteRepository extends JpaRepository<ReadingNote, UUID> {

    List<ReadingNote> findAllByBookIdAndOwnerIdOrderByCreatedAtDesc(UUID bookId, UUID ownerId);

    List<ReadingNote> findAllByBookIdAndOwnerIdAndTypeOrderByCreatedAtDesc(UUID bookId, UUID ownerId, NoteType type);

    Optional<ReadingNote> findByIdAndBookIdAndOwnerId(UUID id, UUID bookId, UUID ownerId);

    long countByOwnerIdAndType(UUID ownerId, NoteType type);

    @Query("""
            select n from ReadingNote n
             where n.ownerId = :owner and (
                   lower(n.content) like :pattern escape '\\')
             order by n.updatedAt desc, n.id desc
            """)
    List<ReadingNote> searchOwn(@Param("owner") UUID owner, @Param("pattern") String pattern, Pageable pageable);
}
