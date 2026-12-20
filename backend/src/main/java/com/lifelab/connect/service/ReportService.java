package com.lifelab.connect.service;

import com.lifelab.common.connect.ContentType;
import com.lifelab.common.connect.PublicItem;
import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.BusinessRuleException;
import com.lifelab.common.exception.ConflictException;
import com.lifelab.common.exception.ErrorCode;
import com.lifelab.common.exception.ResourceNotFoundException;
import com.lifelab.common.journey.MomentText;
import com.lifelab.common.response.PageResponse;
import com.lifelab.connect.dto.ReportRequest;
import com.lifelab.connect.dto.ReportResponse;
import com.lifelab.connect.dto.ResolveReportRequest;
import com.lifelab.connect.entity.Comment;
import com.lifelab.connect.entity.Report;
import com.lifelab.connect.model.ReportStatus;
import com.lifelab.connect.model.ReportTarget;
import com.lifelab.connect.repository.ReportRepository;
import com.lifelab.user.dto.Identity;
import com.lifelab.user.dto.PublicProfileView;
import com.lifelab.user.service.PublicProfileService;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * People report what should not be there; an administrator reads the reports and closes them. A report can only be
 * made about something its reporter can see, and never about oneself.
 */
@Service
public class ReportService {

    private static final int MAX_PAGE_SIZE = 50;

    private final ReportRepository reports;
    private final ContentCatalog catalog;
    private final CommentService comments;
    private final PublicProfileService profiles;
    private final Clock clock;

    public ReportService(ReportRepository reports, ContentCatalog catalog, CommentService comments, PublicProfileService profiles, Clock clock) {
        this.reports = reports;
        this.catalog = catalog;
        this.comments = comments;
        this.profiles = profiles;
        this.clock = clock;
    }

    @Transactional
    public void create(UUID reporterId, ReportRequest r) {
        UUID owner = ownerOf(r.targetType(), r.targetId()).orElseThrow(() -> ResourceNotFoundException.of("The thing you are reporting"));
        if (owner.equals(reporterId)) {
            throw new BusinessRuleException("You cannot report your own content");
        }
        if (reports.existsByReporterIdAndTargetTypeAndTargetIdAndStatus(reporterId, r.targetType(), r.targetId(), ReportStatus.OPEN)) {
            throw new ConflictException("You have already reported this. An administrator will look at it");
        }
        String details = r.details() == null ? "" : r.details().replace("\u0000", "").strip();
        reports.save(new Report(reporterId, r.targetType(), r.targetId(), r.reason(), details.isEmpty() ? null : details));
    }

    @Transactional(readOnly = true)
    public PageResponse<ReportResponse> list(ReportStatus status, int page, int size) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE));
        Page<Report> found = reports.findAllByStatusOrderByCreatedAtAscIdAsc(status == null ? ReportStatus.OPEN : status, pageable);
        Map<UUID, Identity> reporters = profiles.identities(found.getContent().stream().map(Report::getReporterId).collect(Collectors.toSet()));
        return PageResponse.from(found, r -> new ReportResponse(r.getId(), r.getTargetType(), r.getTargetId(), preview(r),
                r.getReason(), r.getDetails(), r.getStatus(), reporters.get(r.getReporterId()), r.getCreatedAt(), r.getResolvedAt(), r.getNote()));
    }

    @Transactional
    public void resolve(UUID adminId, UUID reportId, ResolveReportRequest r) {
        if (r.status() == ReportStatus.OPEN) {
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED, "status must be RESOLVED or DISMISSED");
        }
        Report report = reports.findById(reportId).orElseThrow(() -> ResourceNotFoundException.of("Report"));
        if (report.getStatus() != ReportStatus.OPEN) {
            throw new ConflictException("This report has already been handled");
        }
        if (Boolean.TRUE.equals(r.removeComment())) {
            if (report.getTargetType() != ReportTarget.COMMENT) {
                throw new BusinessRuleException("Only a reported comment can be removed here");
            }
            comments.deleteAsModerator(report.getTargetId());
        }
        String note = r.note() == null || r.note().isBlank() ? null : r.note().strip();
        report.resolve(r.status(), adminId, Instant.now(clock), note);
    }

    /** Who made it, if it still exists and the reporter could have seen it. */
    private Optional<UUID> ownerOf(ReportTarget type, UUID id) {
        return switch (type) {
            case ARTICLE -> catalog.find(ContentType.ARTICLE, id).map(PublicItem::authorId);
            case EXPERIENCE -> catalog.find(ContentType.EXPERIENCE, id).map(PublicItem::authorId);
            case PROFILE -> profiles.findPublic(id).map(PublicProfileView::id);
            case COMMENT -> comments.find(id).filter(c -> catalog.find(c.getTargetType(), c.getTargetId()).isPresent()).map(Comment::getAuthorId);
        };
    }

    private String preview(Report r) {
        return switch (r.getTargetType()) {
            case ARTICLE -> catalog.find(ContentType.ARTICLE, r.getTargetId()).map(PublicItem::title).orElse(null);
            case EXPERIENCE -> catalog.find(ContentType.EXPERIENCE, r.getTargetId()).map(PublicItem::title).orElse(null);
            case PROFILE -> profiles.identities(Set.of(r.getTargetId())).values().stream().findFirst().map(Identity::displayName).orElse(null);
            case COMMENT -> comments.find(r.getTargetId()).map(c -> MomentText.snippet(c.getBody(), 200)).orElse(null);
        };
    }
}
