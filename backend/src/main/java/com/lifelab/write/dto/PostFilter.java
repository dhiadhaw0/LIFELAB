package com.lifelab.write.dto;

import com.lifelab.write.model.PostKind;
import com.lifelab.write.model.PostStatus;

/** Optional criteria for listing the caller's own posts; null means "any". */
public record PostFilter(PostKind kind, PostStatus status, String category, String tag, String query) {
}
