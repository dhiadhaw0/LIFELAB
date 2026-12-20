package com.lifelab.stats.dto;

import com.lifelab.common.stats.Stat;
import com.lifelab.common.stats.StatsArea;
import java.util.List;

/** The headline numbers of every part of LIFELAB, for the person asking. */
public record StatsResponse(List<Section> sections) {

    public record Section(StatsArea area, List<Stat> stats) {
    }
}
