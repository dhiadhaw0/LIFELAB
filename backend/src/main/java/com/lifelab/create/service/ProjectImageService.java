package com.lifelab.create.service;

import com.lifelab.common.exception.BusinessRuleException;
import com.lifelab.common.exception.ConflictException;
import com.lifelab.common.exception.ResourceNotFoundException;
import com.lifelab.common.response.PageResponse;
import com.lifelab.create.dto.GalleryItem;
import com.lifelab.create.dto.ImageCreateRequest;
import com.lifelab.create.dto.ImageResponse;
import com.lifelab.create.dto.ImageUpdateRequest;
import com.lifelab.create.entity.Project;
import com.lifelab.create.entity.ProjectImage;
import com.lifelab.create.mapper.CreateMapper;
import com.lifelab.create.repository.ProjectImageRepository;
import com.lifelab.create.repository.ProjectRepository;
import com.lifelab.create.repository.ProjectStepRepository;
import com.lifelab.storage.dto.FileUrls;
import com.lifelab.storage.model.FilePurpose;
import com.lifelab.storage.service.FileService;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The photos of a project, and the gallery that gathers every photo the user has taken across projects. */
@Service
public class ProjectImageService {

    static final int MAX_IMAGES = 100;
    private static final int MAX_PAGE_SIZE = 60;

    private final ProjectImageRepository images;
    private final ProjectRepository projects;
    private final ProjectStepRepository steps;
    private final FileService files;
    private final CreateMapper mapper;

    public ProjectImageService(ProjectImageRepository images, ProjectRepository projects, ProjectStepRepository steps,
            FileService files, CreateMapper mapper) {
        this.images = images;
        this.projects = projects;
        this.steps = steps;
        this.files = files;
        this.mapper = mapper;
    }

    @Transactional
    public ImageResponse create(UUID ownerId, UUID projectId, ImageCreateRequest r) {
        requireProject(ownerId, projectId);
        if (images.countByProjectId(projectId) >= MAX_IMAGES) {
            throw new BusinessRuleException("A project can have at most " + MAX_IMAGES + " photos");
        }
        files.requireOwnedWithPurpose(ownerId, r.fileId(), FilePurpose.PROJECT_IMAGE);
        if (images.existsByFileId(r.fileId())) {
            throw new ConflictException("That photo is already in a project");
        }
        ProjectImage image = new ProjectImage(projectId, ownerId, r.fileId());
        image.setCaption(blankToNull(r.caption()));
        image.setStepId(checkStep(ownerId, projectId, r.stepId()));
        image.setFinalPhoto(Boolean.TRUE.equals(r.finalPhoto()));
        return mapper.toResponse(images.saveAndFlush(image));
    }

    @Transactional
    public ImageResponse update(UUID ownerId, UUID projectId, UUID id, ImageUpdateRequest r) {
        requireProject(ownerId, projectId);
        ProjectImage image = owned(ownerId, projectId, id);
        image.setCaption(blankToNull(r.caption()));
        image.setStepId(checkStep(ownerId, projectId, r.stepId()));
        if (r.finalPhoto() != null) {
            image.setFinalPhoto(r.finalPhoto());
        }
        return mapper.toResponse(images.saveAndFlush(image));
    }

    @Transactional
    public void delete(UUID ownerId, UUID projectId, UUID id) {
        requireProject(ownerId, projectId);
        ProjectImage image = owned(ownerId, projectId, id);
        UUID file = image.getFileId();
        images.delete(image);
        images.flush();
        files.delete(ownerId, file); // the bytes go with the photo
    }

    /** Every photo, newest first; optionally one project's or only the finished-piece photos. */
    @Transactional(readOnly = true)
    public PageResponse<GalleryItem> gallery(UUID ownerId, UUID projectId, boolean finalOnly, int page, int size) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<ProjectImage> found;
        if (projectId != null && finalOnly) {
            found = images.findAllByOwnerIdAndProjectIdAndFinalPhotoTrue(ownerId, projectId, pageable);
        } else if (projectId != null) {
            found = images.findAllByOwnerIdAndProjectId(ownerId, projectId, pageable);
        } else if (finalOnly) {
            found = images.findAllByOwnerIdAndFinalPhotoTrue(ownerId, pageable);
        } else {
            found = images.findAllByOwnerId(ownerId, pageable);
        }
        Map<UUID, String> titles = projects.findAllById(found.getContent().stream().map(ProjectImage::getProjectId).distinct().toList())
                .stream().collect(Collectors.toMap(Project::getId, Project::getTitle, (a, b) -> a));
        return PageResponse.from(found, i -> new GalleryItem(i.getId(), FileUrls.of(i.getFileId()), i.getCaption(),
                i.isFinalPhoto(), i.getProjectId(), titles.get(i.getProjectId()), i.getStepId(), i.getCreatedAt()));
    }

    private ProjectImage owned(UUID ownerId, UUID projectId, UUID id) {
        return images.findByIdAndProjectIdAndOwnerId(id, projectId, ownerId)
                .orElseThrow(() -> ResourceNotFoundException.of("Photo"));
    }

    private void requireProject(UUID ownerId, UUID projectId) {
        if (projects.findByIdAndOwnerId(projectId, ownerId).isEmpty()) {
            throw ResourceNotFoundException.of("Project");
        }
    }

    /** A photo can be tied to a step of its own project only. */
    private UUID checkStep(UUID ownerId, UUID projectId, UUID stepId) {
        if (stepId == null) {
            return null;
        }
        return steps.findByIdAndProjectIdAndOwnerId(stepId, projectId, ownerId)
                .orElseThrow(() -> ResourceNotFoundException.of("Step")).getId();
    }

    private static String blankToNull(String s) {
        if (s == null) {
            return null;
        }
        String c = s.replace("\u0000", "").strip();
        return c.isEmpty() ? null : c;
    }
}
