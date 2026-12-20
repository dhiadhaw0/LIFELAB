package com.lifelab.user.service;

import com.lifelab.common.response.PageResponse;
import com.lifelab.storage.dto.FileUrls;
import com.lifelab.user.dto.Identity;
import com.lifelab.user.dto.PublicProfileView;
import com.lifelab.user.entity.UserProfile;
import com.lifelab.user.repository.UserProfileRepository;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * What the rest of the application may know about people other than the caller. A profile is only ever public when its
 * owner switched it on; everything else here is limited to a name and a picture, which already go with anything a
 * person does in public.
 */
@Service
public class PublicProfileService {

    private static final int MAX_PAGE_SIZE = 50;

    private final UserProfileRepository profiles;

    public PublicProfileService(UserProfileRepository profiles) {
        this.profiles = profiles;
    }

    /** The public profile of {@code id}, or empty when there is none (unknown, disabled, or private). */
    @Transactional(readOnly = true)
    public Optional<PublicProfileView> findPublic(UUID id) {
        return profiles.findPublicByUserId(id).map(PublicProfileService::view);
    }

    /** The ones among {@code ids} whose profile is public. */
    @Transactional(readOnly = true)
    public Set<UUID> publicAmong(Collection<UUID> ids) {
        return ids.isEmpty() ? Set.of() : new HashSet<>(profiles.findPublicIdsAmong(ids));
    }

    /** The public profiles among {@code ids}, keyed by id. Private and unknown ones are simply absent. */
    @Transactional(readOnly = true)
    public Map<UUID, PublicProfileView> publicViews(Collection<UUID> ids) {
        Map<UUID, PublicProfileView> out = new HashMap<>();
        if (ids.isEmpty()) {
            return out;
        }
        for (UserProfile p : profiles.findEnabledByUserIdIn(new HashSet<>(ids))) {
            if (p.isPublicProfile()) {
                out.put(p.getUserId(), view(p));
            }
        }
        return out;
    }

    /** Name and picture of each enabled account among {@code ids}; unknown ids are simply absent. */
    @Transactional(readOnly = true)
    public Map<UUID, Identity> identities(Collection<UUID> ids) {
        Map<UUID, Identity> out = new HashMap<>();
        if (ids.isEmpty()) {
            return out;
        }
        for (UserProfile p : profiles.findEnabledByUserIdIn(new HashSet<>(ids))) {
            out.put(p.getUserId(), new Identity(p.getUserId(), p.getDisplayName(), FileUrls.of(p.getAvatarFileId()), p.isPublicProfile()));
        }
        return out;
    }

    /** Public profiles by name (a blank query lists everyone who is public), alphabetical. */
    @Transactional(readOnly = true)
    public PageResponse<PublicProfileView> search(String query, int page, int size) {
        String q = query == null ? "" : query.strip().toLowerCase();
        String pattern = "%" + q.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE));
        return PageResponse.from(profiles.searchPublic(pattern, pageable), PublicProfileService::view);
    }

    private static PublicProfileView view(UserProfile p) {
        return new PublicProfileView(p.getUserId(), p.getDisplayName(), p.getBio(), FileUrls.of(p.getAvatarFileId()), p.getCreatedAt());
    }
}
