package com.lifelab.read.repository;

import com.lifelab.read.entity.ReadingListEntry;
import com.lifelab.read.entity.ReadingListEntryId;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReadingListEntryRepository extends JpaRepository<ReadingListEntry, ReadingListEntryId> {

    @Query("select e from ReadingListEntry e where e.id.listId = :listId order by e.position, e.id.bookId")
    List<ReadingListEntry> findAllInOrder(@Param("listId") java.util.UUID listId);

    @Query("select coalesce(max(e.position), -1) from ReadingListEntry e where e.id.listId = :listId")
    int maxPosition(@Param("listId") java.util.UUID listId);

    @Query("select e.id.listId as listId, count(e) as count from ReadingListEntry e where e.id.listId in :listIds group by e.id.listId")
    List<ListCount> countsFor(@Param("listIds") Collection<java.util.UUID> listIds);

    interface ListCount {
        java.util.UUID getListId();

        long getCount();
    }
}
