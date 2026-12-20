package com.lifelab.explore.service;

import com.lifelab.common.connect.ContentType;
import com.lifelab.common.connect.PublicContentSource;
import com.lifelab.common.connect.PublicItem;
import com.lifelab.common.journey.MomentText;
import com.lifelab.explore.repository.ExperienceImageRepository;
import com.lifelab.explore.repository.ExperienceRepository;
import com.lifelab.storage.dto.FileUrls;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Experiences their owner made PUBLIC, for Connect. Private ones are never answered. */
@Component
class ExperienceContent implements PublicContentSource {

    private final ExperienceRepository experiences;
    private final ExperienceImageRepository images;

    ExperienceContent(ExperienceRepository experiences, ExperienceImageRepository images) {
        this.experiences = experiences;
        this.images = images;
    }

    @Override
    public ContentType type() {
        return ContentType.EXPERIENCE;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PublicItem> find(UUID id) {
        return experiences.publicById(id).map(row -> items(List.of(row)).get(0));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PublicItem> findAll(Collection<UUID> ids) {
        return ids.isEmpty() ? List.of() : items(experiences.publicByIds(ids));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PublicItem> latestByAuthors(Collection<UUID> authorIds, int limit) {
        return authorIds.isEmpty() ? List.of() : items(experiences.publicByOwners(authorIds, PageRequest.of(0, limit)));
    }

    @Override
    @Transactional(readOnly = true)
    public long countByAuthors(Collection<UUID> authorIds) {
        return authorIds.isEmpty() ? 0 : experiences.countPublicByOwners(authorIds);
    }

    private List<PublicItem> items(List<ExperienceRepository.PublicRow> rows) {
        Map<UUID, UUID> covers = new HashMap<>();
        if (!rows.isEmpty()) {
            for (var c : images.coversFor(rows.stream().map(ExperienceRepository.PublicRow::getId).toList())) {
                covers.putIfAbsent(c.getExperienceId(), c.getFileId()); // photos arrive cover first
            }
        }
        return rows.stream().map(e -> {
            String description = MomentText.snippet(e.getDescription(), 200);
            String summary = e.getLocation() != null && !e.getLocation().isBlank()
                    ? (description == null ? e.getLocation().strip() : e.getLocation().strip() + " · " + description)
                    : description;
            return new PublicItem(ContentType.EXPERIENCE, e.getId(), e.getOwnerId(), e.getTitle(), summary,
                    FileUrls.of(covers.get(e.getId())), e.getUpdatedAt());
        }).toList();
    }
}
