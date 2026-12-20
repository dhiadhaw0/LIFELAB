package com.lifelab.assistant.controller;

import com.lifelab.assistant.dto.AssistantStatus;
import com.lifelab.assistant.dto.SuggestionRequest;
import com.lifelab.assistant.dto.SuggestionResponse;
import com.lifelab.assistant.service.AssistantService;
import com.lifelab.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The optional AI assistant. Off by default; never reads anything but the text a person submits. */
@RestController
@RequestMapping("/api/v1/assistant")
@Tag(name = "Assistant")
public class AssistantController {

    private final AssistantService assistant;

    public AssistantController(AssistantService assistant) {
        this.assistant = assistant;
    }

    @Operation(summary = "Whether the assistant is available, who would receive submitted text, and today's allowance")
    @GetMapping("/status")
    public AssistantStatus status() {
        return assistant.status(CurrentUser.id());
    }

    @Operation(summary = "Ask for suggestions on a piece of text. Needs `consent: true` each time; nothing is stored. 503 when the assistant is off")
    @PostMapping("/suggestions")
    public SuggestionResponse suggest(@Valid @RequestBody SuggestionRequest request) {
        return assistant.suggest(CurrentUser.id(), request);
    }
}
