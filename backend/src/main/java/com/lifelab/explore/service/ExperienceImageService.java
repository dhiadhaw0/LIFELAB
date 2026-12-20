package com.lifelab.explore.service;

import com.lifelab.common.exception.BusinessRuleException;
import com.lifelab.common.exception.ConflictException;
import com.lifelab.common.exception.ResourceNotFoundException;
import com.lifelab.common.response.PageResponse;
import com.lifelab.explore.dto.GalleryItem;
import com.lifelab.explore.dto.ImageCreateRequest;
import com.lifelab.explore.dto.ImageResponse;
import com.lifelab.explore.dto.ImageUpdateRequest;
import com.lifelab.explore.entity.Experience;
import com.lifelab.explore.entity.ExperienceImage;
import com.lifelab.explore.mapper.ExploreMapper;
import com.lifelab.explore.model.Visibility;
import com.lifelab.explore.repository.ExperienceImageRepository;
import com.lifelab.explore.repository.ExperienceRepository;
import com.lifelab.storage.dto.FileUrls;
import com.lifelab.storage.model.FilePurpose;
import com.lifelab.storage.model.FileVisibility;
import com.lifelab.storage.service.FileService;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The photos of an experience, and the gallery that gathers every photo across experiences. */
@Service
public class ExperienceImageService {

    static final int MAX_IMAGES = 60;
    private static final int MAX_PAGE_SIZE = 60;

    private final ExperienceImageRepository images;
    private final ExperienceRepository experiences;
    private final FileService files;
    private final ExploreMapper mapper;

    public ExperienceImageService(ExperienceImageRepository images, ExperienceRepository experiences, FileService files,
            ExploreMapper mapper) {
        this.images = images;
        this.experiences = experiences;
        this.files = files;
        this.mapper = mapper;
    }

    @Transactional
    public ImageResponse create(UUID ownerId, UUID experienceId, ImageCreateRequest r) {
        Experience experience = requireExperience(ownerId, experienceId);
        if (images.countByExperienceId(experienceId) >= MAX_IMAGES) {
            throw new BusinessRuleException("An experience can have at most " + MAX_IMAGES + " photos");
        }
        files.requireOwnedWithPurpose(ownerId, r.fileId(), FilePurpose.EXPERIENCE_IMAGE);
        if (images.existsByFileId(r.fileId())) {
            throw new ConflictException("That photo is already in an experience");
        }
        ExperienceImage image = new ExperienceImage(experienceId, ownerId, r.fileId());
        image.setCaption(blankToNull(r.caption()));
        if (Boolean.TRUE.equals(r.cover())) {
            clearCover(experienceId, null);
            image.setCover(true);
        }
        images.saveAndFlush(image);
        if (experience.getVisibility() == Visibility.PUBLIC) {
            files.setVisibility(ownerId, r.fileId(), FileVisibility.PUBLIC);
        }
        return mapper.toResponse(image);
    }

    @Transactional
    public ImageResponse update(UUID ownerId, UUID experienceId, UUID id, ImageUpdateRequest r) {
        requireExperience(ownerId, experienceId);
        ExperienceImage image = owned(ownerId, experienceId, id);
        image.setCaption(blankToNull(r.caption()));
        if (r.cover() != null && r.cover() != image.isCover()) {
            if (r.cover()) {
                clearCover(experienceId, id);
            }
            image.setCover(r.cover());
        }
        return mapper.toResponse(images.saveAndFlush(image));
    }

    @Transactional
    public void delete(UUID ownerId, UUID experienceId, UUID id) {
        requireExperience(ownerId, experienceId);
        ExperienceImage image = owned(ownerId, experienceId, id);
        UUID file = image.getFileId();
        images.delete(image);
        images.flush();
        files.delete(ownerId, file); // the bytes go with the photo
    }

    /** Every photo, newest first; optionally one experience's. */
    @Transactional(readOnly = true)
    public PageResponse<GalleryItem> gallery(UUID ownerId, UUID experienceId, int page, int size) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<ExperienceImage> found = experienceId != null
                ? images.findAllByOwnerIdAndExperienceId(ownerId, experienceId, pageable)
                : images.findAllByOwnerId(ownerId, pageable);
        Map<UUID, Experience> byId = experiences.findAllById(found.getContent().stream().map(ExperienceImage::getExperienceId).distinct().toList())
                .stream().collect(Collectors.toMap(Experience::getId, e -> e, (a, b) -> a));
        return PageResponse.from(found, i -> {
            Experience e = byId.get(i.getExperienceId());
            return new GalleryItem(i.getId(), FileUrls.of(i.getFileId()), i.getCaption(), i.getExperienceId(),
                    e == null ? null : e.getTitle(), e == null ? null : e.getLocation(), i.getCreatedAt());
        });
    }

    /** Only one photo can be the cover: the unique index would refuse a second, so the old one is cleared first. */
    private void clearCover(UUID experienceId, UUID except) {
        var current = except == null
                ? images.findAllInOrder(experienceId).stream().filter(ExperienceImage::isCover).toList()
                : images.findAllByExperienceIdAndCoverTrueAndIdNot(experienceId, except);
        current.forEach(i -> i.setCover(false));
        images.flush();
    }

    private ExperienceImage owned(UUID ownerId, UUID experienceId, UUID id) {
        return images.findByIdAndExperienceIdAndOwnerId(id, experienceId, ownerId)
                .orElseThrow(() -> ResourceNotFoundException.of("Photo"));
    }

    private Experience requireExperience(UUID ownerId, UUID experienceId) {
        return experiences.findByIdAndOwnerId(experienceId, ownerId).orElseThrow(() -> ResourceNotFoundException.of("Experience"));
    }

    private static String blankToNull(String s) {
        if (s == null) {
            return null;
        }
        String c = s.replace("\u0000", "").strip();
        return c.isEmpty() ? null : c;
    }
}
