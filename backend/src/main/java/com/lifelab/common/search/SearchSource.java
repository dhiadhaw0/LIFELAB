package com.lifelab.common.search;

import java.util.List;
import java.util.UUID;

/**
 * Implemented by a module to make its owner's own items searchable. The search module collects every implementation, so
 * a module never has to know about search and search never reaches into a module (same seam as the Journey timeline).
 *
 * <p>Implementations look only at {@code ownerId}'s items, return at most {@code limit} hits, and keep every item that
 * contains all the terms in any of its searchable text.
 */
public interface SearchSource {

    SearchKind.Module module();

    List<SearchHit> search(UUID ownerId, SearchTerms terms, int limit);
}
