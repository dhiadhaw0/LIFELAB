package com.lifelab.write.dto;

public record PostStats(
        long total, long drafts, long privatePosts, long published, long articles, long journalEntries, long totalWords) {
}
