package com.lifelab.create.mapper;

import com.lifelab.create.dto.ImageResponse;
import com.lifelab.create.dto.MaterialResponse;
import com.lifelab.create.dto.ProjectResponse;
import com.lifelab.create.dto.ProjectSummary;
import com.lifelab.create.dto.StepResponse;
import com.lifelab.create.entity.Project;
import com.lifelab.create.entity.ProjectImage;
import com.lifelab.create.entity.ProjectMaterial;
import com.lifelab.create.entity.ProjectStep;
import com.lifelab.storage.dto.FileUrls;
import java.math.BigDecimal;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(imports = FileUrls.class)
public interface CreateMapper {

    StepResponse toResponse(ProjectStep step);

    MaterialResponse toResponse(ProjectMaterial material);

    @Mapping(target = "url", expression = "java(FileUrls.of(image.getFileId()))")
    ImageResponse toResponse(ProjectImage image);

    /** Composed by hand: a project's children come from other tables. */
    default ProjectSummary toSummary(Project p, long stepCount, long stepsDone) {
        return new ProjectSummary(p.getId(), p.getTitle(), p.getCategory(), p.getStatus(), p.getDifficulty(),
                p.getProgressPercent(), FileUrls.of(p.getCoverFileId()), p.getStartDate(), p.getTargetDate(),
                p.getCompletedOn(), stepCount, stepsDone, p.getUpdatedAt());
    }

    default ProjectResponse toResponse(Project p, List<ProjectStep> steps, List<ProjectMaterial> materials,
            List<ProjectImage> images) {
        BigDecimal cost = materials.stream().map(ProjectMaterial::getCost).filter(c -> c != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new ProjectResponse(p.getId(), p.getTitle(), p.getDescription(), p.getCategory(), p.getStatus(),
                p.getDifficulty(), p.getProgressPercent(), p.getStartDate(), p.getTargetDate(), p.getCompletedOn(),
                p.getEstimatedBudget(), p.getBudgetCurrency(), cost, p.getNotes(), p.getFinalResult(),
                FileUrls.of(p.getCoverFileId()), p.getVersion(), p.getCreatedAt(), p.getUpdatedAt(),
                steps.stream().map(this::toResponse).toList(),
                materials.stream().map(this::toResponse).toList(),
                images.stream().map(this::toResponse).toList());
    }
}
