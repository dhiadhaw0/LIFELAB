package com.lifelab.storage.controller;

import com.lifelab.security.AuthenticatedUser;
import com.lifelab.security.CurrentUser;
import com.lifelab.storage.dto.FileResponse;
import com.lifelab.storage.model.FilePurpose;
import com.lifelab.storage.model.FileVisibility;
import com.lifelab.storage.service.FileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Duration;
import java.util.UUID;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/files")
@Tag(name = "Files")
public class FileController {

    private final FileService files;

    public FileController(FileService files) {
        this.files = files;
    }

    @Operation(summary = "Upload an image (or PDF attachment). Always PRIVATE until a module publishes it.")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public FileResponse upload(@RequestParam("file") MultipartFile file, @RequestParam("purpose") FilePurpose purpose) {
        if (purpose == FilePurpose.AVATAR) {
            // Avatars go through PUT /users/me/avatar so they are linked to the profile atomically.
            throw new com.lifelab.common.exception.BadRequestException(
                    com.lifelab.common.exception.ErrorCode.BAD_REQUEST, "Use PUT /api/v1/users/me/avatar for avatars");
        }
        return files.upload(CurrentUser.id(), file, purpose, FileVisibility.PRIVATE);
    }

    @Operation(summary = "Download a file. Public files need no login; private files only work for their owner")
    @GetMapping("/{id}")
    public ResponseEntity<InputStreamResource> get(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser viewer) {
        FileService.FileContent content = files.open(id, viewer == null ? null : viewer.id());
        CacheControl cache = content.isPublic()
                ? CacheControl.maxAge(Duration.ofHours(1)).cachePublic()
                : CacheControl.maxAge(Duration.ofMinutes(5)).cachePrivate();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(content.contentType()))
                .contentLength(content.sizeBytes())
                .cacheControl(cache)
                // The same URL answers 200 or 404 depending on the caller's cookie.
                .header(HttpHeaders.VARY, "Cookie")
                // Content is re-encoded server-side, but never let a browser sniff or run it as a page.
                .header("Content-Security-Policy", "default-src 'none'; sandbox")
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().build().toString())
                .body(new InputStreamResource(content.stream()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        files.delete(CurrentUser.id(), id);
    }
}
