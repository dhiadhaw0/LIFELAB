package com.lifelab.connect.service;

import com.lifelab.common.connect.ContentType;
import com.lifelab.common.connect.PublicItem;
import com.lifelab.common.exception.ResourceNotFoundException;
import com.lifelab.common.journey.MomentText;
import com.lifelab.common.response.PageResponse;
import com.lifelab.connect.dto.CommentResponse;
import com.lifelab.connect.entity.Comment;
import com.lifelab.connect.repository.CommentRepository;
import com.lifelab.notification.model.NotificationType;
import com.lifelab.notification.service.NotificationService;
import com.lifelab.user.dto.Identity;
import com.lifelab.user.service.PublicProfileService;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Plain-text comments on public content, oldest first. They are shown to anyone who can read the content, and vanish
 * from view with it if it stops being public. Their author, or the owner of the content, can remove them.
 */
@Service
public class CommentService {

    private static final int MAX_PAGE_SIZE = 50;

    private final CommentRepository comments;
    private final ContentCatalog catalog;
    private final PublicProfileService profiles;
    private final NotificationService notifications;

    public CommentService(CommentRepository comments, ContentCatalog catalog, PublicProfileService profiles, NotificationService notifications) {
        this.comments = comments;
        this.catalog = catalog;
        this.profiles = profiles;
        this.notifications = notifications;
    }

    @Transactional
    public CommentResponse create(UUID authorId, ContentType type, UUID targetId, String body) {
        PublicItem item = catalog.require(type, targetId);
        String text = body.replace("\u0000", "").strip();
        if (text.isEmpty()) {
            throw new com.lifelab.common.exception.BadRequestException(com.lifelab.common.exception.ErrorCode.VALIDATION_FAILED,
                    "A comment cannot be empty");
        }
        Comment saved = comments.saveAndFlush(new Comment(authorId, type, targetId, text));
        notifications.notify(item.authorId(), authorId, NotificationType.COMMENTED, type, targetId, item.title(), MomentText.snippet(text, 140));
        Identity me = profiles.identities(Set.of(authorId)).get(authorId);
        return new CommentResponse(saved.getId(), me, saved.getBody(), saved.getCreatedAt(), true, true);
    }

    /** @param viewerId the caller, or null for an anonymous reader */
    @Transactional(readOnly = true)
    public PageResponse<CommentResponse> list(UUID viewerId, ContentType type, UUID targetId, int page, int size) {
        PublicItem item = catalog.require(type, targetId);
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE));
        Page<Comment> found = comments.findAllByTargetTypeAndTargetIdOrderByCreatedAtAscIdAsc(type, targetId, pageable);
        Map<UUID, Identity> authors = profiles.identities(found.getContent().stream().map(Comment::getAuthorId).collect(Collectors.toSet()));
        boolean owner = item.authorId().equals(viewerId);
        return PageResponse.from(found, c -> {
            boolean mine = c.getAuthorId().equals(viewerId);
            return new CommentResponse(c.getId(), authors.get(c.getAuthorId()), c.getBody(), c.getCreatedAt(), mine, mine || owner);
        });
    }

    /** Removes a comment its author wrote, or one on content the caller owns. Anyone else is told it does not exist. */
    @Transactional
    public void delete(UUID userId, UUID commentId) {
        Comment c = comments.findById(commentId).orElseThrow(() -> ResourceNotFoundException.of("Comment"));
        boolean author = c.getAuthorId().equals(userId);
        boolean owner = catalog.find(c.getTargetType(), c.getTargetId()).map(i -> i.authorId().equals(userId)).orElse(false);
        if (!author && !owner) {
            throw ResourceNotFoundException.of("Comment");
        }
        comments.delete(c);
    }

    /** For moderation: the comment, if it exists, whatever happened to what it was written on. */
    @Transactional(readOnly = true)
    public Optional<Comment> find(UUID commentId) {
        return comments.findById(commentId);
    }

    @Transactional
    public void deleteAsModerator(UUID commentId) {
        comments.findById(commentId).ifPresent(comments::delete);
    }
}
