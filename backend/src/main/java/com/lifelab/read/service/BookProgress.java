package com.lifelab.read.service;

/** Public so the mapper (another package) can use it in generated code. */
public final class BookProgress {

    private BookProgress() {
    }

    /** Whole percent read, or null while the number of pages is unknown. */
    public static Integer percent(int currentPage, Integer totalPages) {
        if (totalPages == null || totalPages <= 0) {
            return null;
        }
        return Math.min(100, (int) Math.floor(currentPage * 100.0 / totalPages));
    }
}
