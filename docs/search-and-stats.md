# Search and statistics

Phase 4a. A search across everything a person owns, and a page of personal numbers. Both are **private to the caller**
and both are computed from the modules' own data when asked: nothing is indexed, copied or stored, so a result can never
be stale.

## The seam (same as the timeline and Connect)

`common.search.SearchSource` and `common.stats.StatsSource` are implemented by each module next to its repositories
(`PostSearch`, `ReadSearch`, `ProjectSearch`, `ExperienceSearch`, `GrowSearch`; `WriteStats`, `ReadStats`, `CreateStats`,
`ExploreStats`, `GrowStats`). The `search` and `stats` modules collect every implementation Spring finds. ArchUnit enforces
that they know no content module and that no content module knows them.

## Search: `GET /api/v1/search?q=&module=&page=&size=` (authenticated)

- Looks through the caller's own: articles (drafts too) and journal entries, books, notes, quotes and saved links,
  projects, experiences (public or not), goals and Grow reflections. It never looks at anyone else's content, public or
  not; finding people is `GET /profiles?q=` in Connect.
- `q` is 2 to 100 characters, up to 5 words. **Every word must appear**, in any order and in any field of the item,
  case-insensitively. `%`, `_` and `\` are ordinary characters. Otherwise 400. `module` is `WRITE`, `READ`, `CREATE`,
  `EXPLORE` or `GROW`. `size` is at most 50.
- How it works: the database is asked for the longest word (`like` with an escaped pattern, newest 200 candidates per
  kind), then every word is checked in code. Each kind contributes at most 50 hits, so one prolific module cannot drown
  the others. Items with every word in the **title** come first, then the most recently changed.
- A hit carries `kind`, `module`, `id`, `parentId` (the book a note or quote is read in), `title`, a plain-text `snippet`
  of about 160 characters around the match (absent when the match is only in the title) and `titleMatch`. The client marks
  the words by splitting text into pieces; it never renders HTML.

## Statistics: `GET /api/v1/stats` (authenticated)

`sections` for Write, Read, Create, Explore and Grow, each a list of `{key, label, value, unit}` that reuses the module's
existing statistics (nothing is recounted differently): articles published, unpublished articles, journal entries, words;
books finished (total and this year), reading now, pages, notes, quotes, average rating; projects completed, this year, in
progress, photos; experiences lived, this year, wishlist, favourites, photos; goals achieved, this year, in progress, habits
kept, journal entries. Moods are never summarised here.

The "year in milestones" chart on the page is the Journey recap (`GET /journey/recap?year=`), not a second implementation.

## Frontend

`/search` (query kept in the address, filter by part of LIFELAB, paged results with the words marked) and `/stats`
(numbers per part, year chart with previous/next year). Both are in the menu.

## Limitations

1. Matching is substring, not linguistic: no stemming, accents are not folded, no typo tolerance. PostgreSQL full-text
   search is the next step if that is ever needed.
2. The most recent 200 candidates of each kind are read before every word is checked, and at most 50 hits per kind are
   kept, so a very common word in a very large library shows the newest hits only.
3. Statistics are all-time or this-year headline numbers; there are no goals or comparisons between people.
