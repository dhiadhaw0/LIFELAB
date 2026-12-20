package com.lifelab.common.journey;

/**
 * The kinds of milestone that appear on the life timeline. Every module contributes the ones that mean something in a
 * life (a published article, a finished book...), never the day-to-day details.
 */
public enum MomentKind {
    ARTICLE_PUBLISHED(Module.WRITE, 4),
    BOOK_FINISHED(Module.READ, 3),
    PROJECT_COMPLETED(Module.CREATE, 2),
    EXPERIENCE_VISITED(Module.EXPLORE, 3),
    GOAL_ACHIEVED(Module.GROW, 1),
    WIN_NOTED(Module.GROW, 5),
    LIFE_MOMENT(Module.JOURNEY, 0);

    /** The part of LIFELAB a milestone comes from. */
    public enum Module {
        WRITE, READ, CREATE, EXPLORE, GROW, JOURNEY
    }

    private final Module module;
    private final int highlightRank;

    MomentKind(Module module, int highlightRank) {
        this.module = module;
        this.highlightRank = highlightRank;
    }

    public Module module() {
        return module;
    }

    /** Lower is more worth showing in a recap's highlights. */
    public int highlightRank() {
        return highlightRank;
    }
}
