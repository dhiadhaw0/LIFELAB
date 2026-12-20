package com.lifelab.read.service;

import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.ConflictException;
import com.lifelab.common.exception.ErrorCode;
import com.lifelab.common.exception.ResourceNotFoundException;
import com.lifelab.common.response.PageResponse;
import com.lifelab.read.dto.LinkRequest;
import com.lifelab.read.dto.LinkResponse;
import com.lifelab.read.dto.LinkUpdateRequest;
import com.lifelab.read.entity.SavedLink;
import com.lifelab.read.mapper.ReadMapper;
import com.lifelab.read.repository.SavedLinkRepository;
import com.lifelab.read.repository.SavedLinkSpecifications;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * External articles and URLs the user wants to read later. The URL is validated and stored; LIFELAB never fetches it
 * (no server-side request to an address chosen by a user), so the title is whatever the user typed, or the site name.
 */
@Service
public class SavedLinkService {

    private static final int MAX_PAGE_SIZE = 50;

    private final SavedLinkRepository links;
    private final ReadMapper mapper;
    private final Clock clock;

    public SavedLinkService(SavedLinkRepository links, ReadMapper mapper, Clock clock) {
        this.links = links;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<LinkResponse> list(UUID ownerId, Boolean read, String query, int page, int size) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        return PageResponse.from(links.findAll(SavedLinkSpecifications.of(ownerId, read, query), pageable), mapper::toResponse);
    }

    @Transactional
    public LinkResponse create(UUID ownerId, LinkRequest r) {
        String url = normalizeUrl(r.url());
        if (links.existsByOwnerIdAndUrl(ownerId, url)) {
            throw new ConflictException("You have already saved that link");
        }
        String title = clean(r.title());
        if (title.isEmpty()) {
            title = LinkHosts.of(url);
        }
        SavedLink link = new SavedLink(ownerId, url, title);
        String note = clean(r.note());
        link.setNote(note.isEmpty() ? null : note);
        return mapper.toResponse(links.saveAndFlush(link));
    }

    @Transactional
    public LinkResponse update(UUID ownerId, UUID id, LinkUpdateRequest r) {
        SavedLink link = owned(ownerId, id);
        String title = clean(r.title());
        link.setTitle(title.isEmpty() ? LinkHosts.of(link.getUrl()) : title);
        String note = clean(r.note());
        link.setNote(note.isEmpty() ? null : note);
        if (r.read() != null && r.read() != link.isRead()) {
            link.setRead(r.read());
            link.setReadAt(r.read() ? Instant.now(clock).truncatedTo(ChronoUnit.MICROS) : null);
        }
        return mapper.toResponse(links.saveAndFlush(link));
    }

    @Transactional
    public void delete(UUID ownerId, UUID id) {
        links.delete(owned(ownerId, id));
    }

    private SavedLink owned(UUID ownerId, UUID id) {
        return links.findByIdAndOwnerId(id, ownerId).orElseThrow(() -> ResourceNotFoundException.of("Link"));
    }

    /** Only absolute http(s) URLs with a host and without embedded credentials are accepted. */
    static String normalizeUrl(String raw) {
        String s = raw.strip();
        URI uri;
        try {
            uri = new URI(s);
        } catch (URISyntaxException e) {
            throw invalid();
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!(scheme.equals("http") || scheme.equals("https")) || uri.getHost() == null || uri.getHost().isBlank()
                || uri.getUserInfo() != null) {
            throw invalid();
        }
        return s;
    }

    private static BadRequestException invalid() {
        return new BadRequestException(ErrorCode.VALIDATION_FAILED, "Enter a full web address starting with http:// or https://");
    }

    private static String clean(String s) {
        return s == null ? "" : s.replace("\u0000", "").strip();
    }
}
