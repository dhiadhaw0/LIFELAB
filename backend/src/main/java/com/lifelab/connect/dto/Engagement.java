package com.lifelab.connect.dto;

/** How people have reacted to something, and what the caller did about it (always false when anonymous). */
public record Engagement(long likes, long comments, boolean liked, boolean bookmarked) {
}
