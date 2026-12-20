package com.lifelab.write.service;

import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.BusinessRuleException;
import com.lifelab.common.exception.ConflictException;
import com.lifelab.common.exception.ErrorCode;
import com.lifelab.common.exception.ResourceNotFoundException;
import com.lifelab.common.response.PageResponse;
import com.lifelab.common.util.UuidV7;
import com.lifelab.storage.dto.FileUrls;
import com.lifelab.storage.model.FilePurpose;
import com.lifelab.storage.model.FileVisibility;
import com.lifelab.storage.service.FileService;
import com.lifelab.user.dto.UserAccount;
import com.lifelab.user.service.UserService;
import com.lifelab.write.dto.AuthorResponse;
import com.lifelab.write.dto.CreatePostRequest;
import com.lifelab.write.dto.PostFilter;
import com.lifelab.write.dto.PostResponse;
import com.lifelab.write.dto.PostStats;
import com.lifelab.write.dto.PostSummary;
import com.lifelab.write.dto.TagCount;
import com.lifelab.write.dto.UpdatePostRequest;
import com.lifelab.write.entity.Post;
import com.lifelab.write.entity.Tag;
import com.lifelab.write.mapper.PostMapper;
import com.lifelab.write.model.PostKind;
import com.lifelab.write.model.PostSortField;
import com.lifelab.write.model.PostStatus;
import com.lifelab.write.repository.PostRepository;
import com.lifelab.write.repository.PostSpecifications;
import com.lifelab.write.repository.TagRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Articles and journal entries. Every operation is scoped to the author; the only read that crosses
 * users is {@link #get} on a PUBLISHED article, and anything else is reported as "not found".
 */
@Service
public class PostService {

    private static final int MAX_PAGE_SIZE = 50;

    private final PostRepository posts;
    private final TagRepository tags;
    private final CategoryCatalog categories;
    private final FileService files;
    private final UserService users;
    private final PostMapper mapper;
    private final Clock clock;

    public PostService(PostRepository posts, TagRepository tags, CategoryCatalog categories, FileService files,
            UserService users, PostMapper mapper, Clock clock) {
        this.posts = posts;
        this.tags = tags;
        this.categories = categories;
        this.files = files;
        this.users = users;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<PostSummary> list(UUID authorId, PostFilter filter, String sort, boolean ascending, int page, int size) {
        Short categoryId = categories.idOfSlug(filter.category());
        Tag tag = null;
        if (filter.tag() != null && !filter.tag().isBlank()) {
            tag = tags.findByName(normalizeTag(filter.tag())).orElse(null);
            if (tag == null) {
                return new PageResponse<>(List.of(), page, size, 0, 0, true); // nobody uses that tag
            }
        }
        PostSortField field = PostSortField.parse(sort);
        // Criteria queries cannot express NULLS LAST; "published" is only meaningful together with status=PUBLISHED.
        Sort.Order order = new Sort.Order(ascending ? Sort.Direction.ASC : Sort.Direction.DESC, field.property());
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(order, new Sort.Order(Sort.Direction.DESC, "id")));
        var spec = PostSpecifications.of(authorId, filter.kind(), filter.status(), categoryId, tag, filter.query());
        return PageResponse.from(posts.findAll(spec, pageable), mapper::toSummary);
    }

    /** @param viewerId the signed-in caller, or null for anonymous readers */
    @Transactional(readOnly = true)
    public PostResponse get(UUID viewerId, UUID id) {
        Post post = posts.findById(id)
                .filter(p -> p.getStatus() == PostStatus.PUBLISHED || p.getAuthorId().equals(viewerId))
                .orElseThrow(() -> ResourceNotFoundException.of("Post"));
        return respond(post, post.getAuthorId().equals(viewerId));
    }

    @Transactional
    public PostResponse create(UUID authorId, CreatePostRequest r) {
        Post post = new Post(authorId, r.kind());
        post.setStatus(r.status() == null ? PostStatus.DRAFT : r.status().toPostStatus());
        applyText(post, r.title(), r.subtitle(), r.content());
        post.setCategoryId(categories.idOfSlug(r.category()));
        post.replaceTags(resolveTags(r.tags()));
        UUID cover = checkCover(authorId, post, r.coverFileId());
        post.setCoverFileId(cover);
        posts.saveAndFlush(post);
        return respond(post, true);
    }

    @Transactional
    public PostResponse update(UUID authorId, UUID id, UpdatePostRequest r) {
        Post post = owned(authorId, id);
        if (post.getVersion() != r.version()) {
            throw new ConflictException("This was changed somewhere else. Reload to see the latest version.");
        }
        // Resolve tags first: the native INSERT inside would flush pending changes and bump the version twice.
        Set<Tag> newTags = resolveTags(r.tags());
        boolean published = post.getStatus() == PostStatus.PUBLISHED;
        if (r.status() != null) {
            if (published) {
                throw new BusinessRuleException("Unpublish this article before changing its status");
            }
            post.setStatus(r.status().toPostStatus());
        }
        applyText(post, r.title(), r.subtitle(), r.content());
        if (published) {
            requirePublishable(post);
        }
        post.setCategoryId(categories.idOfSlug(r.category()));
        post.replaceTags(newTags);

        UUID oldCover = post.getCoverFileId();
        UUID newCover = checkCover(authorId, post, r.coverFileId());
        post.setCoverFileId(newCover);
        posts.saveAndFlush(post);

        if (!Objects.equals(oldCover, newCover)) {
            if (newCover != null && published) {
                files.setVisibility(authorId, newCover, FileVisibility.PUBLIC);
            }
            if (oldCover != null) {
                files.delete(authorId, oldCover); // a cover belongs to exactly one post
            }
        }
        return respond(post, true);
    }

    @Transactional
    public void delete(UUID authorId, UUID id) {
        Post post = owned(authorId, id);
        UUID cover = post.getCoverFileId();
        posts.delete(post);
        posts.flush();
        if (cover != null) {
            files.delete(authorId, cover);
        }
    }

    @Transactional
    public PostResponse publish(UUID authorId, UUID id) {
        Post post = owned(authorId, id);
        if (post.getKind() != PostKind.ARTICLE) {
            throw new BusinessRuleException("Journal entries are private and cannot be published");
        }
        if (post.getStatus() != PostStatus.PUBLISHED) {
            requirePublishable(post);
            post.setStatus(PostStatus.PUBLISHED);
            if (post.getPublishedAt() == null) {
                post.setPublishedAt(Instant.now(clock).truncatedTo(java.time.temporal.ChronoUnit.MICROS)); // PostgreSQL precision
            }
            posts.saveAndFlush(post);
            if (post.getCoverFileId() != null) {
                files.setVisibility(authorId, post.getCoverFileId(), FileVisibility.PUBLIC);
            }
        }
        return respond(post, true);
    }

    @Transactional
    public PostResponse unpublish(UUID authorId, UUID id) {
        Post post = owned(authorId, id);
        if (post.getStatus() == PostStatus.PUBLISHED) {
            post.setStatus(PostStatus.PRIVATE);
            posts.saveAndFlush(post);
            if (post.getCoverFileId() != null) {
                files.setVisibility(authorId, post.getCoverFileId(), FileVisibility.PRIVATE);
            }
        }
        return respond(post, true);
    }

    @Transactional(readOnly = true)
    public PostStats stats(UUID authorId) {
        long drafts = 0, privatePosts = 0, published = 0, articles = 0, journal = 0, words = 0;
        for (var row : posts.statsFor(authorId)) {
            switch (row.getStatus()) {
                case DRAFT -> drafts += row.getPosts();
                case PRIVATE -> privatePosts += row.getPosts();
                case PUBLISHED -> published += row.getPosts();
            }
            if (row.getKind() == PostKind.ARTICLE) {
                articles += row.getPosts();
            } else {
                journal += row.getPosts();
            }
            words += row.getWords();
        }
        return new PostStats(drafts + privatePosts + published, drafts, privatePosts, published, articles, journal, words);
    }

    @Transactional(readOnly = true)
    public List<TagCount> tagsOf(UUID authorId) {
        return tags.findTagUsesByAuthor(authorId).stream().map(t -> new TagCount(t.getName(), t.getUses())).toList();
    }

    // ---- helpers ----

    private Post owned(UUID authorId, UUID id) {
        return posts.findByIdAndAuthorId(id, authorId).orElseThrow(() -> ResourceNotFoundException.of("Post"));
    }

    private PostResponse respond(Post post, boolean mine) {
        UserAccount a = users.getById(post.getAuthorId());
        return mapper.toResponse(post, new AuthorResponse(a.id(), a.displayName(), FileUrls.of(a.avatarFileId())), mine);
    }

    private static void requirePublishable(Post post) {
        if (post.getTitle().isBlank()) {
            throw new BusinessRuleException("Add a title before publishing");
        }
        if (post.getWordCount() == 0) {
            throw new BusinessRuleException("Write something before publishing");
        }
    }

    private static void applyText(Post post, String title, String subtitle, String content) {
        post.setTitle(clean(title).strip());
        String sub = clean(subtitle).strip();
        post.setSubtitle(sub.isEmpty() ? null : sub);
        String body = clean(content);
        post.setContent(body);
        String plain = MarkdownText.plain(body);
        post.setWordCount(MarkdownText.wordCount(plain));
        post.setExcerpt(MarkdownText.excerpt(plain));
    }

    /** PostgreSQL text cannot hold NUL; strip it rather than fail with a 500. */
    private static String clean(String s) {
        return s == null ? "" : s.replace("\u0000", "");
    }

    /** Verifies the cover is the caller's own cover image and not already used by another post. */
    private UUID checkCover(UUID authorId, Post post, UUID coverFileId) {
        if (coverFileId == null || coverFileId.equals(post.getCoverFileId())) {
            return coverFileId;
        }
        files.requireOwnedWithPurpose(authorId, coverFileId, FilePurpose.POST_COVER);
        if (posts.existsByCoverFileIdAndIdNot(coverFileId, post.getId())) {
            throw new ConflictException("That image is already the cover of another post");
        }
        return coverFileId;
    }

    private Set<Tag> resolveTags(List<String> raw) {
        Set<String> names = new LinkedHashSet<>();
        if (raw != null) {
            raw.forEach(t -> names.add(normalizeTag(t)));
        }
        if (names.isEmpty()) {
            return Set.of();
        }
        names.forEach(n -> tags.insertIfAbsent(UuidV7.generate(), n));
        return new HashSet<>(tags.findAllByNameIn(names));
    }

    static String normalizeTag(String raw) {
        String n = raw.strip().toLowerCase(Locale.ROOT).replaceAll("\\s+", "-");
        if (n.isEmpty() || n.length() > 30) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "Tags must be 1 to 30 characters");
        }
        return n;
    }
}
