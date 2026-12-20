package com.lifelab.connect.service;

import com.lifelab.common.connect.ContentType;
import com.lifelab.common.connect.PublicContentSource;
import com.lifelab.common.connect.PublicItem;
import com.lifelab.common.exception.ResourceNotFoundException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** All the public content of LIFELAB, whichever module it comes from. It only ever knows what is public right now. */
@Component
public class ContentCatalog {

    static final Comparator<PublicItem> NEWEST_FIRST = Comparator.comparing(PublicItem::at).reversed()
            .thenComparing(PublicItem::id, Comparator.reverseOrder());

    private final Map<ContentType, PublicContentSource> sources = new EnumMap<>(ContentType.class);

    public ContentCatalog(List<PublicContentSource> all) {
        all.forEach(s -> sources.put(s.type(), s));
    }

    public Optional<PublicItem> find(ContentType type, UUID id) {
        return source(type).find(id);
    }

    public PublicItem require(ContentType type, UUID id) {
        return find(type, id).orElseThrow(() -> ResourceNotFoundException.of(type == ContentType.ARTICLE ? "Article" : "Experience"));
    }

    public List<PublicItem> findAll(ContentType type, Collection<UUID> ids) {
        return source(type).findAll(ids);
    }

    /** The newest public items of the given authors across every kind of content, newest first, at most {@code limit}. */
    public List<PublicItem> latestByAuthors(Collection<UUID> authors, int limit) {
        List<PublicItem> all = new ArrayList<>();
        sources.values().forEach(s -> all.addAll(s.latestByAuthors(authors, limit)));
        all.sort(NEWEST_FIRST);
        return all.size() > limit ? new ArrayList<>(all.subList(0, limit)) : all;
    }

    public long countByAuthors(Collection<UUID> authors) {
        return sources.values().stream().mapToLong(s -> s.countByAuthors(authors)).sum();
    }

    /** The public items among the given references, keyed by type and id. */
    public Map<ContentKey, PublicItem> resolve(Collection<ContentKey> keys) {
        Map<ContentType, List<UUID>> byType = new EnumMap<>(ContentType.class);
        keys.forEach(k -> byType.computeIfAbsent(k.type(), t -> new ArrayList<>()).add(k.id()));
        Map<ContentKey, PublicItem> out = new HashMap<>();
        byType.forEach((type, ids) -> findAll(type, ids).forEach(i -> out.put(new ContentKey(i.type(), i.id()), i)));
        return out;
    }

    private PublicContentSource source(ContentType type) {
        PublicContentSource s = sources.get(type);
        if (s == null) {
            throw new IllegalStateException("No public content source for " + type);
        }
        return s;
    }

    public record ContentKey(ContentType type, UUID id) {
    }
}
