package com.lifelab.connect.controller;

import com.lifelab.common.response.PageResponse;
import com.lifelab.connect.dto.ContentCard;
import com.lifelab.connect.service.CommunityService;
import com.lifelab.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/feed")
@Tag(name = "Connect")
public class FeedController {

    private final CommunityService community;

    public FeedController(CommunityService community) {
        this.community = community;
    }

    @Operation(summary = "What the people I follow have made public, newest first")
    @GetMapping
    public PageResponse<ContentCard> feed(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return community.feed(CurrentUser.id(), page, size);
    }
}
