package com.lifelab.common.search;

/** What a search hit is, and which part of LIFELAB it lives in. */
public enum SearchKind {
    ARTICLE(Module.WRITE),
    JOURNAL_ENTRY(Module.WRITE),
    BOOK(Module.READ),
    NOTE(Module.READ),
    QUOTE(Module.READ),
    LINK(Module.READ),
    PROJECT(Module.CREATE),
    EXPERIENCE(Module.EXPLORE),
    GOAL(Module.GROW),
    GROW_ENTRY(Module.GROW),
    IDEA(Module.INSPIRE),
    CHALLENGE(Module.INSPIRE);

    public enum Module {
        WRITE, READ, CREATE, EXPLORE, GROW, INSPIRE
    }

    private final Module module;

    SearchKind(Module module) {
        this.module = module;
    }

    public Module module() {
        return module;
    }
}
