import { fileIdFromUrl } from "./api";
import type { Post, PostDraft } from "./types";

export function draftFrom(post: Post): PostDraft {
  return {
    title: post.title,
    subtitle: post.subtitle ?? "",
    content: post.content,
    category: post.category?.slug ?? "",
    tags: post.tags,
    coverFileId: fileIdFromUrl(post.coverUrl),
    status: post.status === "PRIVATE" ? "PRIVATE" : "DRAFT",
  };
}

export function sameDraft(a: PostDraft, b: PostDraft): boolean {
  return (
    a.title === b.title &&
    a.subtitle === b.subtitle &&
    a.content === b.content &&
    a.category === b.category &&
    a.coverFileId === b.coverFileId &&
    a.status === b.status &&
    a.tags.length === b.tags.length &&
    a.tags.every((t, i) => t === b.tags[i])
  );
}
