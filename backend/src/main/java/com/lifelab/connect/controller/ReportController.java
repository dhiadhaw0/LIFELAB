package com.lifelab.connect.controller;

import com.lifelab.common.response.PageResponse;
import com.lifelab.connect.dto.ReportRequest;
import com.lifelab.connect.dto.ReportResponse;
import com.lifelab.connect.dto.ResolveReportRequest;
import com.lifelab.connect.model.ReportStatus;
import com.lifelab.connect.service.ReportService;
import com.lifelab.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Connect")
public class ReportController {

    private final ReportService reports;

    public ReportController(ReportService reports) {
        this.reports = reports;
    }

    @Operation(summary = "Report an article, experience, comment or profile for an administrator to look at")
    @PostMapping("/api/v1/reports")
    @ResponseStatus(HttpStatus.CREATED)
    public void report(@Valid @RequestBody ReportRequest request) {
        reports.create(CurrentUser.id(), request);
    }

    @Operation(summary = "Administrators: the reports with the given status (OPEN by default), oldest first")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/api/v1/admin/reports")
    public PageResponse<ReportResponse> list(@RequestParam(required = false) ReportStatus status, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return reports.list(status, page, size);
    }

    @Operation(summary = "Administrators: close a report as RESOLVED or DISMISSED, optionally removing the reported comment")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/api/v1/admin/reports/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resolve(@PathVariable UUID id, @Valid @RequestBody ResolveReportRequest request) {
        reports.resolve(CurrentUser.id(), id, request);
    }
}
