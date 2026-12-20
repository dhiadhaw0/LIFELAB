package com.lifelab.write.service;

import com.lifelab.common.connect.ContentType;
import com.lifelab.common.connect.PublicContentSource;
import com.lifelab.common.connect.PublicItem;
import com.lifelab.common.journey.MomentText;
import com.lifelab.storage.dto.FileUrls;
import com.lifelab.write.repository.PostRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Published articles, for Connect. Drafts, private posts and journal entries are never public, so never answered. */
@Component
class ArticleContent implements PublicContentSource {

    private final PostRepository posts;

    ArticleContent(PostRepository posts) {
        this.posts = posts;
    }

    @Override
    public ContentType type() {
        return ContentType.ARTICLE;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PublicItem> find(UUID id) {
        return posts.publicById(id).map(ArticleContent::item);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PublicItem> findAll(Collection<UUID> ids) {
        return ids.isEmpty() ? List.of() : posts.publicByIds(ids).stream().map(ArticleContent::item).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PublicItem> latestByAuthors(Collection<UUID> authorIds, int limit) {
        return authorIds.isEmpty() ? List.of()
                : posts.publicByAuthors(authorIds, PageRequest.of(0, limit)).stream().map(ArticleContent::item).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long countByAuthors(Collection<UUID> authorIds) {
        return authorIds.isEmpty() ? 0 : posts.countPublicByAuthors(authorIds);
    }

    private static PublicItem item(PostRepository.PublicRow p) {
        String summary = MomentText.snippet(p.getSubtitle(), 200);
        return new PublicItem(ContentType.ARTICLE, p.getId(), p.getAuthorId(), MomentText.orElse(p.getTitle(), "Untitled article"),
                summary != null ? summary : MomentText.snippet(p.getExcerpt(), 200), FileUrls.of(p.getCoverFileId()), p.getPublishedAt());
    }
}
