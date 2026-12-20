package com.lifelab.connect.service;

import com.lifelab.common.connect.ContentType;
import com.lifelab.common.connect.PublicItem;
import com.lifelab.common.exception.BusinessRuleException;
import com.lifelab.common.response.PageResponse;
import com.lifelab.common.util.UuidV7;
import com.lifelab.connect.dto.BookmarkEntry;
import com.lifelab.connect.dto.ContentCard;
import com.lifelab.connect.entity.Bookmark;
import com.lifelab.connect.repository.BookmarkRepository;
import com.lifelab.connect.service.ContentCatalog.ContentKey;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What a person keeps to read later. Private to them. */
@Service
public class BookmarkService {

    static final int MAX_PER_USER = 2000;
    private static final int MAX_PAGE_SIZE = 50;

    private final BookmarkRepository bookmarks;
    private final ContentCatalog catalog;
    private final EngagementService engagement;

    public BookmarkService(BookmarkRepository bookmarks, ContentCatalog catalog, EngagementService engagement) {
        this.bookmarks = bookmarks;
        this.catalog = catalog;
        this.engagement = engagement;
    }

    @Transactional
    public void add(UUID userId, ContentType type, UUID id) {
        catalog.require(type, id);
        if (bookmarks.countByUserId(userId) >= MAX_PER_USER) {
            throw new BusinessRuleException("You can keep up to " + MAX_PER_USER + " bookmarks");
        }
        bookmarks.insertIgnore(UuidV7.generate(), userId, type.name(), id);
    }

    @Transactional
    public void remove(UUID userId, ContentType type, UUID id) {
        bookmarks.remove(userId, type, id);
    }

    @Transactional(readOnly = true)
    public PageResponse<BookmarkEntry> list(UUID userId, int page, int size) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE));
        Page<Bookmark> found = bookmarks.findAllByUserIdOrderByCreatedAtDescIdDesc(userId, pageable);
        Map<ContentKey, PublicItem> items = catalog.resolve(
                found.getContent().stream().map(b -> new ContentKey(b.getTargetType(), b.getTargetId())).toList());
        List<PublicItem> available = found.getContent().stream().map(b -> items.get(new ContentKey(b.getTargetType(), b.getTargetId())))
                .filter(java.util.Objects::nonNull).toList();
        Map<ContentKey, ContentCard> cards = engagement.cards(userId, available).stream()
                .collect(Collectors.toMap(c -> new ContentKey(c.type(), c.id()), c -> c));
        return PageResponse.from(found, b -> {
            ContentCard card = cards.get(new ContentKey(b.getTargetType(), b.getTargetId()));
            return new BookmarkEntry(b.getTargetType(), b.getTargetId(), card != null, card, b.getCreatedAt());
        });
    }
}
