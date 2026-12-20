package com.lifelab.explore.mapper;

import com.lifelab.explore.dto.AuthorResponse;
import com.lifelab.explore.dto.ExperienceResponse;
import com.lifelab.explore.dto.ExperienceSummary;
import com.lifelab.explore.dto.ImageResponse;
import com.lifelab.explore.entity.Experience;
import com.lifelab.explore.entity.ExperienceImage;
import com.lifelab.storage.dto.FileUrls;
import java.util.List;
import java.util.UUID;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(imports = FileUrls.class)
public interface ExploreMapper {

    @Mapping(target = "url", expression = "java(FileUrls.of(image.getFileId()))")
    ImageResponse toResponse(ExperienceImage image);

    /** Composed by hand: the cover and the photos come from another table. */
    default ExperienceSummary toSummary(Experience e, UUID coverFileId) {
        return new ExperienceSummary(e.getId(), e.getTitle(), e.getKind(), e.getStatus(), e.getLocation(), e.getCategory(),
                e.getStartDate(), e.getEndDate(), rating(e.getRating()), e.isFavorite(), e.getVisibility(),
                FileUrls.of(coverFileId), e.getUpdatedAt());
    }

    default ExperienceResponse toResponse(Experience e, List<ExperienceImage> images, AuthorResponse author, boolean mine) {
        UUID cover = images.isEmpty() ? null : images.get(0).getFileId(); // photos arrive cover first
        return new ExperienceResponse(e.getId(), e.getTitle(), e.getKind(), e.getStatus(), e.getDescription(), e.getTips(),
                e.getLocation(), e.getCategory(), e.getLatitude(), e.getLongitude(), e.getStartDate(), e.getEndDate(),
                rating(e.getRating()), e.isFavorite(), e.getVisibility(), FileUrls.of(cover), e.getVersion(), e.getCreatedAt(),
                e.getUpdatedAt(), images.stream().map(this::toResponse).toList(), author, mine);
    }

    private static Integer rating(Short rating) {
        return rating == null ? null : rating.intValue();
    }
}
