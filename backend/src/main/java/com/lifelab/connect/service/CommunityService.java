package com.lifelab.connect.service;

import com.lifelab.common.connect.PublicItem;
import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.ErrorCode;
import com.lifelab.common.exception.ResourceNotFoundException;
import com.lifelab.common.response.PageResponse;
import com.lifelab.connect.dto.ContentCard;
import com.lifelab.connect.dto.PersonResponse;
import com.lifelab.connect.dto.ProfileResponse;
import com.lifelab.connect.repository.FollowRepository;
import com.lifelab.user.dto.PublicProfileView;
import com.lifelab.user.service.PublicProfileService;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Public profiles, the people directory, and the feed of the people someone follows. */
@Service
public class CommunityService {

    private static final int MAX_PAGE_SIZE = 50;
    /** Page and size together may not reach further than this many items: the sources are merged in memory. */
    static final int MAX_WINDOW = 1000;

    private final PublicProfileService profiles;
    private final FollowRepository follows;
    private final FollowService followService;
    private final ContentCatalog catalog;
    private final EngagementService engagement;

    public CommunityService(PublicProfileService profiles, FollowRepository follows, FollowService followService, ContentCatalog catalog,
            EngagementService engagement) {
        this.profiles = profiles;
        this.follows = follows;
        this.followService = followService;
        this.catalog = catalog;
        this.engagement = engagement;
    }

    /** @param viewerId the caller, or null for an anonymous reader */
    @Transactional(readOnly = true)
    public ProfileResponse profile(UUID viewerId, UUID id) {
        PublicProfileView v = profiles.findPublic(id).orElseThrow(() -> ResourceNotFoundException.of("Profile"));
        return new ProfileResponse(v.id(), v.displayName(), v.bio(), v.avatarUrl(), v.memberSince(), follows.countByFolloweeId(id),
                follows.countByFollowerId(id), catalog.countByAuthors(List.of(id)), id.equals(viewerId),
                viewerId != null && follows.existsByFollowerIdAndFolloweeId(viewerId, id));
    }

    /** What someone with a public profile has made public, newest first. */
    @Transactional(readOnly = true)
    public PageResponse<ContentCard> content(UUID viewerId, UUID id, int page, int size) {
        profiles.findPublic(id).orElseThrow(() -> ResourceNotFoundException.of("Profile"));
        return window(viewerId, Set.of(id), page, size);
    }

    /** What the people {@code viewerId} follows have made public, newest first. Private profiles contribute nothing. */
    @Transactional(readOnly = true)
    public PageResponse<ContentCard> feed(UUID viewerId, int page, int size) {
        Set<UUID> authors = profiles.publicAmong(follows.followeeIds(viewerId));
        return window(viewerId, authors, page, size);
    }

    @Transactional(readOnly = true)
    public PageResponse<PersonResponse> people(UUID viewerId, String query, int page, int size) {
        PageResponse<PublicProfileView> found = profiles.search(query, page, size);
        Set<UUID> followed = followService.followedAmong(viewerId, found.items().stream().map(PublicProfileView::id).toList());
        return new PageResponse<>(
                found.items().stream()
                        .map(v -> new PersonResponse(v.id(), v.displayName(), v.bio(), v.avatarUrl(), followed.contains(v.id()), v.id().equals(viewerId)))
                        .toList(),
                found.page(), found.size(), found.totalItems(), found.totalPages(), found.last());
    }

    private PageResponse<ContentCard> window(UUID viewerId, Set<UUID> authors, int page, int size) {
        int pageSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        int pageNo = Math.max(page, 0);
        int window = (pageNo + 1) * pageSize;
        if (window > MAX_WINDOW) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "That is further back than the feed goes");
        }
        long total = catalog.countByAuthors(authors);
        List<PublicItem> items = catalog.latestByAuthors(authors, window).stream().skip((long) pageNo * pageSize).limit(pageSize).collect(Collectors.toList());
        int totalPages = (int) Math.ceil(total / (double) pageSize);
        return new PageResponse<>(engagement.cards(viewerId, items), pageNo, pageSize, total, totalPages, pageNo + 1 >= totalPages);
    }
}
