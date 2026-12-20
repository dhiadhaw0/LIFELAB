package com.lifelab.connect.service;

import com.lifelab.common.exception.BusinessRuleException;
import com.lifelab.common.exception.ResourceNotFoundException;
import com.lifelab.common.response.PageResponse;
import com.lifelab.common.util.UuidV7;
import com.lifelab.connect.dto.PersonResponse;
import com.lifelab.connect.entity.Follow;
import com.lifelab.connect.repository.FollowRepository;
import com.lifelab.notification.model.NotificationType;
import com.lifelab.notification.service.NotificationService;
import com.lifelab.user.dto.PublicProfileView;
import com.lifelab.user.service.PublicProfileService;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Following people. Only people with a public profile can be followed, and nobody can follow themselves. */
@Service
public class FollowService {

    static final int MAX_FOLLOWING = 1000;
    private static final int MAX_PAGE_SIZE = 50;

    private final FollowRepository follows;
    private final PublicProfileService profiles;
    private final NotificationService notifications;

    public FollowService(FollowRepository follows, PublicProfileService profiles, NotificationService notifications) {
        this.follows = follows;
        this.profiles = profiles;
        this.notifications = notifications;
    }

    /** Idempotent. The person hears about a new follower once, however often the follow is repeated or undone. */
    @Transactional
    public void follow(UUID me, UUID target) {
        if (me.equals(target)) {
            throw new BusinessRuleException("You cannot follow yourself");
        }
        profiles.findPublic(target).orElseThrow(() -> ResourceNotFoundException.of("Profile"));
        if (follows.countByFollowerId(me) >= MAX_FOLLOWING) {
            throw new BusinessRuleException("You can follow up to " + MAX_FOLLOWING + " people");
        }
        if (follows.insertIgnore(UuidV7.generate(), me, target) == 1) {
            notifications.notify(target, me, NotificationType.FOLLOWED, null, null, null, null);
        }
    }

    @Transactional
    public void unfollow(UUID me, UUID target) {
        follows.remove(me, target);
    }

    @Transactional(readOnly = true)
    public PageResponse<PersonResponse> followers(UUID viewer, UUID profileId, int page, int size) {
        requirePublic(profileId);
        Page<Follow> found = follows.findAllByFolloweeIdOrderByCreatedAtDescIdDesc(profileId, pageable(page, size));
        return people(viewer, found, Follow::getFollowerId);
    }

    @Transactional(readOnly = true)
    public PageResponse<PersonResponse> following(UUID viewer, UUID profileId, int page, int size) {
        requirePublic(profileId);
        Page<Follow> found = follows.findAllByFollowerIdOrderByCreatedAtDescIdDesc(profileId, pageable(page, size));
        return people(viewer, found, Follow::getFolloweeId);
    }

    /** The people among {@code ids} that {@code viewer} follows. */
    @Transactional(readOnly = true)
    public Set<UUID> followedAmong(UUID viewer, Collection<UUID> ids) {
        return viewer == null || ids.isEmpty() ? Set.of() : new HashSet<>(follows.followedAmong(viewer, ids));
    }

    /**
     * Pages are cut from the follow rows, then people who keep their profile private are left out, so a page can hold
     * fewer people than its size. The totals count every follow.
     */
    private PageResponse<PersonResponse> people(UUID viewer, Page<Follow> found, Function<Follow, UUID> who) {
        List<UUID> ids = found.getContent().stream().map(who).toList();
        Map<UUID, PublicProfileView> views = profiles.publicViews(ids);
        Set<UUID> followed = followedAmong(viewer, ids);
        return PageResponse.from(found, f -> {
            PublicProfileView v = views.get(who.apply(f));
            return v == null ? null
                    : new PersonResponse(v.id(), v.displayName(), v.bio(), v.avatarUrl(), followed.contains(v.id()), v.id().equals(viewer));
        }).withoutNulls();
    }

    private void requirePublic(UUID profileId) {
        profiles.findPublic(profileId).orElseThrow(() -> ResourceNotFoundException.of("Profile"));
    }

    private static PageRequest pageable(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE));
    }
}
