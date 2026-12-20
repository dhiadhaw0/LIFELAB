package com.lifelab.stats.controller;

import com.lifelab.security.CurrentUser;
import com.lifelab.stats.dto.StatsResponse;
import com.lifelab.stats.service.StatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/stats")
@Tag(name = "Statistics")
public class StatsController {

    private final StatsService stats;

    public StatsController(StatsService stats) {
        this.stats = stats;
    }

    @Operation(summary = "My statistics across Write, Read, Create, Explore and Grow. Private: only ever about the caller")
    @GetMapping
    public StatsResponse overview() {
        return stats.overview(CurrentUser.id());
    }
}
