"use client";

import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { SESSION_KEY } from "@/features/auth/hooks";
import { connectApi } from "./api";
import type { ContentType, ReportInput } from "./types";

/** Every Connect query lives under this key, so one invalidation refreshes counts, lists and notifications together. */
export const connectKey = ["connect"] as const;

export const PAGE_SIZE = 12;

// What other people did changes without us: never trust a cached copy for long.
const live = { staleTime: 0, placeholderData: keepPreviousData } as const;

export function useFeed(page: number) {
  return useQuery({ queryKey: [...connectKey, "feed", page], queryFn: () => connectApi.feed({ page, size: PAGE_SIZE }), ...live });
}

export function usePeople(q: string, page: number) {
  return useQuery({ queryKey: [...connectKey, "people", q, page], queryFn: () => connectApi.people(q, { page, size: PAGE_SIZE }), ...live });
}

export function useProfile(id: string) {
  return useQuery({ queryKey: [...connectKey, "profile", id], queryFn: () => connectApi.profile(id), staleTime: 0, retry: false });
}

export function useProfileContent(id: string, page: number) {
  return useQuery({ queryKey: [...connectKey, "profile-content", id, page], queryFn: () => connectApi.profileContent(id, { page, size: PAGE_SIZE }), ...live });
}

export function usePeopleList(kind: "followers" | "following", id: string, page: number, enabled: boolean) {
  return useQuery({
    queryKey: [...connectKey, kind, id, page],
    queryFn: () => (kind === "followers" ? connectApi.followers(id, { page, size: PAGE_SIZE }) : connectApi.following(id, { page, size: PAGE_SIZE })),
    enabled,
    ...live,
  });
}

export function useEngagement(type: ContentType, id: string) {
  return useQuery({ queryKey: [...connectKey, "engagement", type, id], queryFn: () => connectApi.engagement(type, id), staleTime: 0 });
}

export function useBookmarks(page: number) {
  return useQuery({ queryKey: [...connectKey, "bookmarks", page], queryFn: () => connectApi.bookmarks({ page, size: PAGE_SIZE }), ...live });
}

export function useComments(type: ContentType, id: string, page: number) {
  return useQuery({ queryKey: [...connectKey, "comments", type, id, page], queryFn: () => connectApi.comments(type, id, { page, size: 20 }), ...live });
}

export function useNotifications(unreadOnly: boolean, page: number) {
  return useQuery({ queryKey: [...connectKey, "notifications", unreadOnly, page], queryFn: () => connectApi.notifications(unreadOnly, { page, size: 20 }), ...live });
}

/** The badge next to Connect. Checked now and then; only asked for while signed in. */
export function useUnreadCount(enabled = true) {
  return useQuery({
    queryKey: [...connectKey, "unread-count"],
    queryFn: () => connectApi.unreadCount(),
    enabled,
    staleTime: 20_000,
    refetchInterval: 60_000,
    select: (d) => d.count,
  });
}

export function useConnectMutations() {
  const client = useQueryClient();
  const refresh = () => client.invalidateQueries({ queryKey: connectKey });
  const on = { onSuccess: refresh };
  return {
    follow: useMutation({ mutationFn: (userId: string) => connectApi.follow(userId), ...on }),
    unfollow: useMutation({ mutationFn: (userId: string) => connectApi.unfollow(userId), ...on }),
    like: useMutation({ mutationFn: (t: { type: ContentType; id: string }) => connectApi.like(t.type, t.id), ...on }),
    unlike: useMutation({ mutationFn: (t: { type: ContentType; id: string }) => connectApi.unlike(t.type, t.id), ...on }),
    bookmark: useMutation({ mutationFn: (t: { type: ContentType; id: string }) => connectApi.bookmark(t.type, t.id), ...on }),
    unbookmark: useMutation({ mutationFn: (t: { type: ContentType; id: string }) => connectApi.unbookmark(t.type, t.id), ...on }),
    comment: useMutation({ mutationFn: (t: { type: ContentType; id: string; body: string }) => connectApi.comment(t.type, t.id, t.body), ...on }),
    deleteComment: useMutation({ mutationFn: (id: string) => connectApi.deleteComment(id), ...on }),
    markRead: useMutation({ mutationFn: (id: string) => connectApi.markRead(id), ...on }),
    markAllRead: useMutation({ mutationFn: () => connectApi.markAllRead(), ...on }),
    report: useMutation({ mutationFn: (input: ReportInput) => connectApi.report(input) }),
  };
}

/** Public or private profile. The server returns the fresh user, which becomes the cached session. */
export function useSetVisibility() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (publicProfile: boolean) => connectApi.setVisibility(publicProfile),
    onSuccess: (user) => {
      qc.setQueryData(SESSION_KEY, user);
      qc.invalidateQueries({ queryKey: connectKey });
    },
  });
}
