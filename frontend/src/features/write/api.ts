import { api } from "@/lib/api/client";
import type { PageResponse } from "@/lib/api/types";
import type { Category, Post, PostDraft, PostFilters, PostKind, PostStats, PostSummary, TagCount } from "./types";

export type UploadedFile = { id: string; url: string };

/** Body of PUT /posts/{id}: a full replacement, so absent fields are cleared by the server. */
export function toUpdateBody(draft: PostDraft, version: number, published: boolean) {
  return {
    version,
    title: draft.title,
    subtitle: draft.subtitle,
    content: draft.content,
    category: draft.category || undefined,
    tags: draft.tags,
    coverFileId: draft.coverFileId ?? undefined,
    // A published article keeps its status; the server rejects an attempt to change it.
    status: published ? undefined : draft.status,
  };
}

export const writeApi = {
  list: (f: PostFilters) =>
    api.get<PageResponse<PostSummary>>("/posts", { query: { ...f } }),
  get: (id: string) => api.get<Post>(`/posts/${id}`),
  create: (kind: PostKind) => api.post<Post>("/posts", { kind }),
  update: (id: string, draft: PostDraft, version: number, published: boolean) =>
    api.put<Post>(`/posts/${id}`, toUpdateBody(draft, version, published)),
  remove: (id: string) => api.delete(`/posts/${id}`),
  publish: (id: string) => api.post<Post>(`/posts/${id}/publish`),
  unpublish: (id: string) => api.post<Post>(`/posts/${id}/unpublish`),
  stats: () => api.get<PostStats>("/posts/stats"),
  tags: () => api.get<TagCount[]>("/posts/tags"),
  categories: () => api.get<Category[]>("/posts/categories"),
  uploadCover: (file: File) => {
    const form = new FormData();
    form.append("file", file);
    form.append("purpose", "POST_COVER");
    return api.post<UploadedFile>("/files", form);
  },
};

export function fileIdFromUrl(url: string | undefined): string | null {
  return url ? (url.split("/").pop() ?? null) : null;
}
