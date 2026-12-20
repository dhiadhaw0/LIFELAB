package com.lifelab.create.controller;

import com.lifelab.common.response.PageResponse;
import com.lifelab.create.dto.CategoryCount;
import com.lifelab.create.dto.GalleryItem;
import com.lifelab.create.dto.ImageCreateRequest;
import com.lifelab.create.dto.ImageResponse;
import com.lifelab.create.dto.ImageUpdateRequest;
import com.lifelab.create.dto.MaterialRequest;
import com.lifelab.create.dto.MaterialResponse;
import com.lifelab.create.dto.ProjectFilter;
import com.lifelab.create.dto.ProjectRequest;
import com.lifelab.create.dto.ProjectResponse;
import com.lifelab.create.dto.ProjectStats;
import com.lifelab.create.dto.ProjectSummary;
import com.lifelab.create.dto.StatusRequest;
import com.lifelab.create.dto.StepOrderRequest;
import com.lifelab.create.dto.StepRequest;
import com.lifelab.create.dto.StepResponse;
import com.lifelab.create.model.Difficulty;
import com.lifelab.create.model.ProjectStatus;
import com.lifelab.create.service.ProjectImageService;
import com.lifelab.create.service.ProjectMaterialService;
import com.lifelab.create.service.ProjectService;
import com.lifelab.create.service.ProjectStepService;
import com.lifelab.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Creative projects and everything inside them. All of it is private to the signed-in user. */
@RestController
@RequestMapping("/api/v1/projects")
@Tag(name = "Create")
public class ProjectController {

    private final ProjectService projects;
    private final ProjectStepService steps;
    private final ProjectMaterialService materials;
    private final ProjectImageService images;

    public ProjectController(ProjectService projects, ProjectStepService steps, ProjectMaterialService materials,
            ProjectImageService images) {
        this.projects = projects;
        this.steps = steps;
        this.materials = materials;
        this.images = images;
    }

    @Operation(summary = "List my projects with filtering, search, sorting and paging")
    @GetMapping
    public PageResponse<ProjectSummary> list(
            @RequestParam(required = false) ProjectStatus status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Difficulty difficulty,
            @RequestParam(name = "q", required = false) String query,
            @Parameter(description = "updated | created | title | target | progress")
            @RequestParam(defaultValue = "updated") String sort,
            @RequestParam(defaultValue = "desc") String dir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return projects.list(CurrentUser.id(), new ProjectFilter(status, category, difficulty, query), sort,
                "asc".equalsIgnoreCase(dir), page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectResponse create(@Valid @RequestBody ProjectRequest request) {
        return projects.create(CurrentUser.id(), request);
    }

    @GetMapping("/{id}")
    public ProjectResponse get(@PathVariable UUID id) {
        return projects.get(CurrentUser.id(), id);
    }

    @Operation(summary = "Replace a project's details. `version` is required (409 when stale)")
    @PutMapping("/{id}")
    public ProjectResponse update(@PathVariable UUID id, @Valid @RequestBody ProjectRequest request) {
        return projects.update(CurrentUser.id(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        projects.delete(CurrentUser.id(), id);
    }

    @Operation(summary = "Change the status only; progress and dates follow (completing ticks every step)")
    @PutMapping("/{id}/status")
    public ProjectResponse status(@PathVariable UUID id, @Valid @RequestBody StatusRequest request) {
        return projects.setStatus(CurrentUser.id(), id, request.status());
    }

    @Operation(summary = "Dashboard: counts per status, active projects, completions per month, photos")
    @GetMapping("/stats")
    public ProjectStats stats() {
        return projects.stats(CurrentUser.id());
    }

    @Operation(summary = "My project categories with how many projects each has")
    @GetMapping("/categories")
    public List<CategoryCount> categories() {
        return projects.categories(CurrentUser.id());
    }

    @Operation(summary = "The photo gallery across projects, newest first")
    @GetMapping("/gallery")
    public PageResponse<GalleryItem> gallery(
            @RequestParam(required = false) UUID projectId,
            @Parameter(description = "Only photos of finished pieces") @RequestParam(defaultValue = "false") boolean finalOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "24") int size) {
        return images.gallery(CurrentUser.id(), projectId, finalOnly, page, size);
    }

    // ---- steps ----

    @PostMapping("/{id}/steps")
    @ResponseStatus(HttpStatus.CREATED)
    public StepResponse addStep(@PathVariable UUID id, @Valid @RequestBody StepRequest request) {
        return steps.create(CurrentUser.id(), id, request);
    }

    @PutMapping("/{id}/steps/{stepId}")
    public StepResponse updateStep(@PathVariable UUID id, @PathVariable UUID stepId, @Valid @RequestBody StepRequest request) {
        return steps.update(CurrentUser.id(), id, stepId, request);
    }

    @DeleteMapping("/{id}/steps/{stepId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteStep(@PathVariable UUID id, @PathVariable UUID stepId) {
        steps.delete(CurrentUser.id(), id, stepId);
    }

    @Operation(summary = "Reorder the steps; the body must list every step of the project")
    @PutMapping("/{id}/steps/order")
    public List<StepResponse> reorderSteps(@PathVariable UUID id, @Valid @RequestBody StepOrderRequest request) {
        return steps.reorder(CurrentUser.id(), id, request.stepIds());
    }

    // ---- materials and tools ----

    @PostMapping("/{id}/materials")
    @ResponseStatus(HttpStatus.CREATED)
    public MaterialResponse addMaterial(@PathVariable UUID id, @Valid @RequestBody MaterialRequest request) {
        return materials.create(CurrentUser.id(), id, request);
    }

    @PutMapping("/{id}/materials/{materialId}")
    public MaterialResponse updateMaterial(@PathVariable UUID id, @PathVariable UUID materialId,
            @Valid @RequestBody MaterialRequest request) {
        return materials.update(CurrentUser.id(), id, materialId, request);
    }

    @DeleteMapping("/{id}/materials/{materialId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMaterial(@PathVariable UUID id, @PathVariable UUID materialId) {
        materials.delete(CurrentUser.id(), id, materialId);
    }

    // ---- photos ----

    @Operation(summary = "Add an uploaded photo (purpose PROJECT_IMAGE) to the project's gallery")
    @PostMapping("/{id}/images")
    @ResponseStatus(HttpStatus.CREATED)
    public ImageResponse addImage(@PathVariable UUID id, @Valid @RequestBody ImageCreateRequest request) {
        return images.create(CurrentUser.id(), id, request);
    }

    @PutMapping("/{id}/images/{imageId}")
    public ImageResponse updateImage(@PathVariable UUID id, @PathVariable UUID imageId, @Valid @RequestBody ImageUpdateRequest request) {
        return images.update(CurrentUser.id(), id, imageId, request);
    }

    @DeleteMapping("/{id}/images/{imageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteImage(@PathVariable UUID id, @PathVariable UUID imageId) {
        images.delete(CurrentUser.id(), id, imageId);
    }
}
