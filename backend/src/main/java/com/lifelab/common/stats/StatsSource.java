package com.lifelab.common.stats;

import java.util.List;
import java.util.UUID;

/**
 * Implemented by a module to report a few headline numbers about its owner's own data. The stats module collects every
 * implementation (same seam as the timeline and search), so a module never knows about the statistics page and the page
 * never reaches into a module. Implementations should reuse the module's existing statistics rather than recount.
 */
public interface StatsSource {

    StatsArea area();

    List<Stat> stats(UUID ownerId);
}
