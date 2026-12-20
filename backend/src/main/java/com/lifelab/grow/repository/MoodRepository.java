package com.lifelab.grow.repository;

import com.lifelab.grow.entity.MoodEntry;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MoodRepository extends JpaRepository<MoodEntry, UUID> {

    Optional<MoodEntry> findByOwnerIdAndEntryDate(UUID ownerId, LocalDate entryDate);

    List<MoodEntry> findAllByOwnerIdAndEntryDateBetweenOrderByEntryDate(UUID ownerId, LocalDate from, LocalDate to);
}
