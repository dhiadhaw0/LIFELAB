/** Mirrors com.lifelab.write.dto.* on the backend. Null fields are omitted by the server. */
export type PostKind = "ARTICLE" | "JOURNAL";
export type PostStatus = "DRAFT" | "PRIVATE" | "PUBLISHED";
/** The statuses a client may set while saving; publishing has its own endpoint. */
export type SaveStatus = "DRAFT" | "PRIVATE";

export type Category = { slug: string; name: string };

export type PostSummary = {
  id: string;
  kind: PostKind;
  status: PostStatus;
  title: string;
  subtitle?: string;
  excerpt: string;
  wordCount: number;
  readingMinutes: number;
  category?: Category;
  tags: string[];
  coverUrl?: string;
  createdAt: string;
  updatedAt: string;
  publishedAt?: string;
};

export type Author = { id: string; displayName: string; avatarUrl?: string };

export type Post = PostSummary & {
  content: string;
  author: Author;
  /** True when the signed-in viewer wrote it. */
  mine: boolean;
  /** Optimistic-lock token: send it back on update. */
  version: number;
};

export type PostStats = {
  total: number;
  drafts: number;
  privatePosts: number;
  published: number;
  articles: number;
  journalEntries: number;
  totalWords: number;
};

export type TagCount = { name: string; uses: number };

export type PostFilters = {
  kind?: PostKind;
  status?: PostStatus;
  category?: string;
  tag?: string;
  q?: string;
  sort?: "updated" | "created" | "title";
  dir?: "asc" | "desc";
  page?: number;
  size?: number;
};

/** The editable part of a post: exactly what the autosave compares and sends. */
export type PostDraft = {
  title: string;
  subtitle: string;
  content: string;
  /** Category slug, "" for none. */
  category: string;
  tags: string[];
  coverFileId: string | null;
  /** Only meaningful while the post is not published. */
  status: SaveStatus;
};

export const KIND_LABEL: Record<PostKind, string> = { ARTICLE: "Article", JOURNAL: "Journal entry" };
export const STATUS_LABEL: Record<PostStatus, string> = { DRAFT: "Draft", PRIVATE: "Private", PUBLISHED: "Published" };
