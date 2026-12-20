package com.lifelab.write.mapper;

import com.lifelab.storage.dto.FileUrls;
import com.lifelab.write.dto.AuthorResponse;
import com.lifelab.write.dto.PostResponse;
import com.lifelab.write.dto.PostSummary;
import com.lifelab.write.entity.Post;
import com.lifelab.write.entity.Tag;
import com.lifelab.write.service.CategoryCatalog;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.beans.factory.annotation.Autowired;

@Mapper(imports = FileUrls.class)
public abstract class PostMapper {

    @Autowired
    protected CategoryCatalog categories;

    @Mapping(target = "category", expression = "java(categories.toResponse(post.getCategoryId()))")
    @Mapping(target = "coverUrl", expression = "java(FileUrls.of(post.getCoverFileId()))")
    @Mapping(target = "readingMinutes", expression = "java(com.lifelab.write.service.ReadingTime.minutes(post.getWordCount()))")
    public abstract PostSummary toSummary(Post post);

    public PostResponse toResponse(Post post, AuthorResponse author, boolean mine) {
        PostSummary s = toSummary(post);
        return new PostResponse(s.id(), s.kind(), s.status(), s.title(), s.subtitle(), post.getContent(), s.excerpt(),
                s.wordCount(), s.readingMinutes(), s.category(), s.tags(), s.coverUrl(), author, mine,
                post.getVersion(), s.createdAt(), s.updatedAt(), s.publishedAt());
    }

    protected List<String> tagNames(Set<Tag> tags) {
        return tags.stream().map(Tag::getName).sorted(Comparator.naturalOrder()).toList();
    }
}
