import type { CurrentUser } from "@/features/auth/types";
import { api } from "@/lib/api/client";
import type { PageResponse } from "@/lib/api/types";
import type {
  BookmarkEntry,
  CommentItem,
  ContentCard,
  ContentType,
  Engagement,
  NotificationItem,
  Person,
  Profile,
  ReportInput,
} from "./types";

type Paging = { page?: number; size?: number };

export const connectApi = {
  feed: (p: Paging) => api.get<PageResponse<ContentCard>>("/feed", { query: p }),
  people: (q: string, p: Paging) => api.get<PageResponse<Person>>("/profiles", { query: { q, ...p } }),
  profile: (id: string) => api.get<Profile>(`/profiles/${id}`),
  profileContent: (id: string, p: Paging) => api.get<PageResponse<ContentCard>>(`/profiles/${id}/content`, { query: p }),
  followers: (id: string, p: Paging) => api.get<PageResponse<Person>>(`/profiles/${id}/followers`, { query: p }),
  following: (id: string, p: Paging) => api.get<PageResponse<Person>>(`/profiles/${id}/following`, { query: p }),
  follow: (userId: string) => api.post<void>("/follows", { userId }),
  unfollow: (userId: string) => api.delete<void>("/follows", undefined, { query: { userId } }),

  engagement: (type: ContentType, id: string) => api.get<Engagement>("/likes", { query: { targetType: type, targetId: id } }),
  like: (type: ContentType, id: string) => api.post<Engagement>("/likes", { targetType: type, targetId: id }),
  unlike: (type: ContentType, id: string) => api.delete<void>("/likes", undefined, { query: { targetType: type, targetId: id } }),

  bookmarks: (p: Paging) => api.get<PageResponse<BookmarkEntry>>("/bookmarks", { query: p }),
  bookmark: (type: ContentType, id: string) => api.post<void>("/bookmarks", { targetType: type, targetId: id }),
  unbookmark: (type: ContentType, id: string) => api.delete<void>("/bookmarks", undefined, { query: { targetType: type, targetId: id } }),

  comments: (type: ContentType, id: string, p: Paging) =>
    api.get<PageResponse<CommentItem>>("/comments", { query: { targetType: type, targetId: id, ...p } }),
  comment: (type: ContentType, id: string, body: string) => api.post<CommentItem>("/comments", { targetType: type, targetId: id, body }),
  deleteComment: (id: string) => api.delete<void>(`/comments/${id}`),

  notifications: (unreadOnly: boolean, p: Paging) =>
    api.get<PageResponse<NotificationItem>>("/notifications", { query: { unreadOnly: unreadOnly || undefined, ...p } }),
  unreadCount: () => api.get<{ count: number }>("/notifications/unread-count"),
  markRead: (id: string) => api.put<void>(`/notifications/${id}/read`),
  markAllRead: () => api.post<void>("/notifications/read-all"),

  report: (input: ReportInput) => api.post<void>("/reports", input),
  setVisibility: (publicProfile: boolean) => api.put<CurrentUser>("/users/me/visibility", { publicProfile }),
};
