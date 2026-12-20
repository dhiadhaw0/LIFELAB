package com.lifelab.grow.mapper;

import com.lifelab.grow.dto.GoalResponse;
import com.lifelab.grow.dto.GoalSummary;
import com.lifelab.grow.dto.JournalResponse;
import com.lifelab.grow.dto.MilestoneResponse;
import com.lifelab.grow.dto.MoodResponse;
import com.lifelab.grow.dto.ObjectiveResponse;
import com.lifelab.grow.entity.Goal;
import com.lifelab.grow.entity.GoalMilestone;
import com.lifelab.grow.entity.JournalEntry;
import com.lifelab.grow.entity.MoodEntry;
import com.lifelab.grow.entity.WeeklyObjective;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * Entities never leave the service layer. The one-to-one conversions are generated; the ones that need extra context
 * (a computed progress, a goal's title) are composed by hand with the extra values as parameters, which MapStruct never
 * applies on its own to other fields.
 */
@Mapper(componentModel = "spring")
public interface GrowMapper {

    MilestoneResponse toResponse(GoalMilestone milestone);

    JournalResponse toResponse(JournalEntry entry);

    @Mapping(source = "entryDate", target = "date")
    MoodResponse toResponse(MoodEntry entry);

    default GoalSummary toSummary(Goal g, int progressPercent, int milestoneCount, int milestonesDone) {
        return new GoalSummary(g.getId(), g.getTitle(), g.getCategory(), g.getStatus(), g.getTargetDate(), g.getAchievedOn(),
                progressPercent, milestoneCount, milestonesDone, g.getUpdatedAt());
    }

    default GoalResponse toResponse(Goal g, int progressPercent, List<GoalMilestone> milestones) {
        return new GoalResponse(g.getId(), g.getTitle(), g.getDescription(), g.getCategory(), g.getStatus(), g.getTargetDate(),
                g.getAchievedOn(), progressPercent, g.getVersion(), g.getCreatedAt(), g.getUpdatedAt(),
                milestones.stream().map(this::toResponse).toList());
    }

    default ObjectiveResponse toResponse(WeeklyObjective o, String goalTitle) {
        return new ObjectiveResponse(o.getId(), o.getWeekStart(), o.getTitle(), o.isDone(), o.getGoalId(), goalTitle);
    }
}
