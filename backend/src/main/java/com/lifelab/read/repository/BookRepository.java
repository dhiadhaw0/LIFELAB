package com.lifelab.read.repository;

import org.springframework.data.domain.Pageable;
import com.lifelab.read.entity.Book;
import com.lifelab.read.model.BookStatus;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookRepository extends JpaRepository<Book, UUID>, JpaSpecificationExecutor<Book> {

    Optional<Book> findByIdAndOwnerId(UUID id, UUID ownerId);

    List<Book> findAllByIdInAndOwnerId(Collection<UUID> ids, UUID ownerId);

    boolean existsByCoverFileIdAndIdNot(UUID coverFileId, UUID id);

    List<Book> findTop5ByOwnerIdAndStatusOrderByUpdatedAtDesc(UUID ownerId, BookStatus status);

    @Query("select b.status as status, count(b) as count from Book b where b.ownerId = :owner group by b.status")
    List<StatusCount> countByStatus(@Param("owner") UUID owner);

    @Query("select coalesce(sum(b.currentPage), 0) from Book b where b.ownerId = :owner")
    long totalPagesRead(@Param("owner") UUID owner);

    @Query("select avg(b.rating) from Book b where b.ownerId = :owner and b.rating is not null")
    Double averageRating(@Param("owner") UUID owner);

    @Query("select b.finishedOn from Book b where b.ownerId = :owner and b.status = com.lifelab.read.model.BookStatus.COMPLETED and b.finishedOn >= :from")
    List<LocalDate> finishedSince(@Param("owner") UUID owner, @Param("from") LocalDate from);

    @Query("select b.category as category, count(b) as count from Book b where b.ownerId = :owner and b.category is not null group by b.category order by count(b) desc, b.category")
    List<CategoryCountRow> categoryCounts(@Param("owner") UUID owner);

    interface StatusCount {
        BookStatus getStatus();

        long getCount();
    }

    interface CategoryCountRow {
        String getCategory();

        long getCount();
    }

    @Query("""
            select b.id as id, b.title as title, b.author as author, b.finishedOn as finishedOn
              from Book b
             where b.ownerId = :owner and b.status = com.lifelab.read.model.BookStatus.COMPLETED
               and b.finishedOn between :from and :to
             order by b.finishedOn desc, b.id desc
            """)
    List<FinishedRow> finishedBetween(@Param("owner") UUID owner, @Param("from") java.time.LocalDate from,
            @Param("to") java.time.LocalDate to, org.springframework.data.domain.Pageable page);

    @Query("""
            select count(b) from Book b
             where b.ownerId = :owner and b.status = com.lifelab.read.model.BookStatus.COMPLETED
               and b.finishedOn between :from and :to
            """)
    long countFinishedBetween(@Param("owner") UUID owner, @Param("from") java.time.LocalDate from, @Param("to") java.time.LocalDate to);

    interface FinishedRow {
        UUID getId();

        String getTitle();

        String getAuthor();

        java.time.LocalDate getFinishedOn();
    }

    @Query("""
            select b from Book b
             where b.ownerId = :owner and (
                   lower(b.title) like :pattern escape '\\' or
                   lower(b.author) like :pattern escape '\\' or
                   lower(b.review) like :pattern escape '\\' or
                   lower(b.category) like :pattern escape '\\')
             order by b.updatedAt desc, b.id desc
            """)
    List<Book> searchOwn(@Param("owner") UUID owner, @Param("pattern") String pattern, Pageable pageable);
}
