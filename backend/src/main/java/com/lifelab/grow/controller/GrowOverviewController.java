package com.lifelab.grow.controller;

import com.lifelab.grow.dto.GrowOverview;
import com.lifelab.grow.service.GrowOverviewService;
import com.lifelab.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/grow")
@Tag(name = "Grow")
public class GrowOverviewController {

    private final GrowOverviewService overview;

    public GrowOverviewController(GrowOverviewService overview) {
        this.overview = overview;
    }

    @Operation(summary = "Today at a glance: goals, habits, this week's objectives, mood and journal counts")
    @GetMapping("/overview")
    public GrowOverview overview(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return overview.overview(CurrentUser.id(), today);
    }
}
