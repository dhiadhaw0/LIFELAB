"use client";

import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { writeApi } from "./api";
import type { Post, PostFilters, PostKind } from "./types";

export const postsKey = ["posts"] as const;
export const postKey = (id: string) => ["post", id] as const;

export function usePosts(filters: PostFilters) {
  return useQuery({
    queryKey: [...postsKey, "list", filters],
    queryFn: () => writeApi.list(filters),
    placeholderData: keepPreviousData,
  });
}

export function usePost(id: string) {
  return useQuery({ queryKey: postKey(id), queryFn: () => writeApi.get(id), retry: false, staleTime: 0 });
}

export function usePostStats() {
  return useQuery({ queryKey: [...postsKey, "stats"], queryFn: writeApi.stats });
}

export function useMyTags() {
  return useQuery({ queryKey: [...postsKey, "tags"], queryFn: writeApi.tags });
}

/** Categories are seeded reference data and never change while the app is open. */
export function useCategories() {
  return useQuery({ queryKey: [...postsKey, "categories"], queryFn: writeApi.categories, staleTime: Infinity });
}

export function useCreatePost() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (kind: PostKind) => writeApi.create(kind),
    onSuccess: (post) => {
      qc.setQueryData(postKey(post.id), post);
      qc.invalidateQueries({ queryKey: postsKey });
    },
  });
}

export function useDeletePost() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => writeApi.remove(id),
    onSuccess: (_, id) => {
      qc.removeQueries({ queryKey: postKey(id) });
      qc.invalidateQueries({ queryKey: postsKey });
    },
  });
}

/** Publish and unpublish both return the fresh post. */
export function usePublishing() {
  const qc = useQueryClient();
  const done = (post: Post) => {
    qc.setQueryData(postKey(post.id), post);
    qc.invalidateQueries({ queryKey: postsKey });
  };
  return {
    publish: useMutation({ mutationFn: (id: string) => writeApi.publish(id), onSuccess: done }),
    unpublish: useMutation({ mutationFn: (id: string) => writeApi.unpublish(id), onSuccess: done }),
  };
}
