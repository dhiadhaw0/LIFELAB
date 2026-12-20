package com.lifelab.common.connect;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Implemented by a module for the content it lets anyone read. Connect resolves every like, comment, bookmark and feed
 * entry through these, so it never learns how a module stores things and never shows what has stopped being public:
 * every method answers only for items that are public <em>right now</em>.
 */
public interface PublicContentSource {

    ContentType type();

    Optional<PublicItem> find(UUID id);

    List<PublicItem> findAll(Collection<UUID> ids);

    /** The newest public items written by any of {@code authorIds}, newest first, at most {@code limit}. */
    List<PublicItem> latestByAuthors(Collection<UUID> authorIds, int limit);

    long countByAuthors(Collection<UUID> authorIds);
}
