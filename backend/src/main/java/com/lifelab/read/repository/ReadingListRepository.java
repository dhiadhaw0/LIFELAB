package com.lifelab.read.repository;

import com.lifelab.read.entity.ReadingList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReadingListRepository extends JpaRepository<ReadingList, UUID> {

    Optional<ReadingList> findByIdAndOwnerId(UUID id, UUID ownerId);

    List<ReadingList> findAllByOwnerIdOrderByUpdatedAtDesc(UUID ownerId);

    boolean existsByOwnerIdAndNameIgnoreCase(UUID ownerId, String name);

    boolean existsByOwnerIdAndNameIgnoreCaseAndIdNot(UUID ownerId, String name, UUID id);
}
