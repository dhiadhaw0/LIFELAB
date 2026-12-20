package com.lifelab.create.service;

/** Progress arithmetic, kept out of the mapper (see LinkHosts: a helper inside a MapStruct mapper applies implicitly). */
final class ProjectProgress {

    private ProjectProgress() {
    }

    static int percent(long done, long total) {
        if (total <= 0) {
            return 0;
        }
        return (int) Math.round(100.0 * done / total);
    }
}
