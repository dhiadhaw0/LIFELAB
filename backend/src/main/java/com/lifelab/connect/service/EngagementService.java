package com.lifelab.connect.service;

import com.lifelab.common.connect.ContentType;
import com.lifelab.common.connect.PublicItem;
import com.lifelab.common.util.UuidV7;
import com.lifelab.connect.dto.ContentCard;
import com.lifelab.connect.dto.Engagement;
import com.lifelab.connect.repository.BookmarkRepository;
import com.lifelab.connect.repository.CommentRepository;
import com.lifelab.connect.repository.LikeRepository;
import com.lifelab.connect.service.ContentCatalog.ContentKey;
import com.lifelab.notification.model.NotificationType;
import com.lifelab.notification.service.NotificationService;
import com.lifelab.user.dto.Identity;
import com.lifelab.user.service.PublicProfileService;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Likes, and the counts and flags that go with every public item shown anywhere in Connect. */
@Service
public class EngagementService {

    private final ContentCatalog catalog;
    private final LikeRepository likes;
    private final CommentRepository comments;
    private final BookmarkRepository bookmarks;
    private final PublicProfileService profiles;
    private final NotificationService notifications;

    public EngagementService(ContentCatalog catalog, LikeRepository likes, CommentRepository comments, BookmarkRepository bookmarks,
            PublicProfileService profiles, NotificationService notifications) {
        this.catalog = catalog;
        this.likes = likes;
        this.comments = comments;
        this.bookmarks = bookmarks;
        this.profiles = profiles;
        this.notifications = notifications;
    }

    /** Likes a public item. Liking twice is the same as liking once; the author hears about it the first time only. */
    @Transactional
    public Engagement like(UUID userId, ContentType type, UUID id) {
        PublicItem item = catalog.require(type, id);
        if (likes.insertIgnore(UuidV7.generate(), userId, type.name(), id) == 1) {
            notifications.notify(item.authorId(), userId, NotificationType.LIKED, type, id, item.title(), null);
        }
        return engagement(userId, item);
    }

    /** Takes a like back. Works even when the item has stopped being public, so nothing is left behind. */
    @Transactional
    public void unlike(UUID userId, ContentType type, UUID id) {
        likes.remove(userId, type, id);
    }

    /** The counts for one public item, and what the caller did about it (nothing, when anonymous). 404 when not public. */
    @Transactional(readOnly = true)
    public Engagement engagementFor(UUID viewerId, ContentType type, UUID id) {
        return engagement(viewerId, catalog.require(type, id));
    }

    @Transactional(readOnly = true)
    public Engagement engagement(UUID viewerId, PublicItem item) {
        return forItems(viewerId, List.of(item)).get(new ContentKey(item.type(), item.id()));
    }

    /** Counts and the caller's own flags for many items at once. */
    @Transactional(readOnly = true)
    public Map<ContentKey, Engagement> forItems(UUID viewerId, Collection<PublicItem> items) {
        Map<ContentType, List<UUID>> byType = new EnumMap<>(ContentType.class);
        items.forEach(i -> byType.computeIfAbsent(i.type(), t -> new java.util.ArrayList<>()).add(i.id()));
        Map<ContentKey, Engagement> out = new HashMap<>();
        byType.forEach((type, ids) -> {
            Map<UUID, Long> likeCounts = likes.countsFor(type, ids).stream().collect(Collectors.toMap(LikeRepository.Count::getTargetId, LikeRepository.Count::getTotal));
            Map<UUID, Long> commentCounts = comments.countsFor(type, ids).stream()
                    .collect(Collectors.toMap(CommentRepository.CommentCount::getTargetId, CommentRepository.CommentCount::getTotal));
            Set<UUID> liked = viewerId == null ? Set.of() : new HashSet<>(likes.likedAmong(viewerId, type, ids));
            Set<UUID> saved = viewerId == null ? Set.of() : new HashSet<>(bookmarks.bookmarkedAmong(viewerId, type, ids));
            ids.forEach(id -> out.put(new ContentKey(type, id),
                    new Engagement(likeCounts.getOrDefault(id, 0L), commentCounts.getOrDefault(id, 0L), liked.contains(id), saved.contains(id))));
        });
        return out;
    }

    /** Items with their authors and engagement, in the order given. */
    @Transactional(readOnly = true)
    public List<ContentCard> cards(UUID viewerId, List<PublicItem> items) {
        if (items.isEmpty()) {
            return List.of();
        }
        Map<ContentKey, Engagement> engagement = forItems(viewerId, items);
        Map<UUID, Identity> authors = profiles.identities(items.stream().map(PublicItem::authorId).collect(Collectors.toSet()));
        return items.stream()
                .map(i -> new ContentCard(i.type(), i.id(), i.title(), i.summary(), i.coverUrl(), i.at(), authors.get(i.authorId()),
                        engagement.get(new ContentKey(i.type(), i.id()))))
                .toList();
    }
}
