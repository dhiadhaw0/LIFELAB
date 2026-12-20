package com.lifelab.connect.repository;

import com.lifelab.connect.entity.Report;
import com.lifelab.connect.model.ReportStatus;
import com.lifelab.connect.model.ReportTarget;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportRepository extends JpaRepository<Report, UUID> {

    boolean existsByReporterIdAndTargetTypeAndTargetIdAndStatus(UUID reporterId, ReportTarget type, UUID target, ReportStatus status);

    Page<Report> findAllByStatusOrderByCreatedAtAscIdAsc(ReportStatus status, Pageable pageable);
}
