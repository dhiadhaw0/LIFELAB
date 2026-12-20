/** Mirrors com.lifelab.connect.dto.*, com.lifelab.notification.dto.* and com.lifelab.user.dto.Identity. Null fields are omitted. */
export type ContentType = "ARTICLE" | "EXPERIENCE";
export type ReportTarget = ContentType | "COMMENT" | "PROFILE";
export type ReportReason = "SPAM" | "HARASSMENT" | "INAPPROPRIATE" | "OTHER";
export type ReportStatus = "OPEN" | "RESOLVED" | "DISMISSED";
export type NotificationType = "FOLLOWED" | "LIKED" | "COMMENTED";

export const CONTENT_LABEL: Record<ContentType, string> = { ARTICLE: "Article", EXPERIENCE: "Experience" };

export const REPORT_REASON_LABEL: Record<ReportReason, string> = {
  SPAM: "Spam",
  HARASSMENT: "Harassment",
  INAPPROPRIATE: "Inappropriate",
  OTHER: "Something else",
};

/** A person as shown next to what they did in public. Never an e-mail address. */
export type Identity = {
  id: string;
  displayName: string;
  avatarUrl?: string;
  /** Whether there is a public profile to link to. */
  profilePublic: boolean;
};

export type Engagement = { likes: number; comments: number; liked: boolean; bookmarked: boolean };

export type ContentCard = {
  type: ContentType;
  id: string;
  title: string;
  summary?: string;
  coverUrl?: string;
  at: string;
  author?: Identity;
  engagement: Engagement;
};

export type Person = {
  id: string;
  displayName: string;
  bio?: string;
  avatarUrl?: string;
  following: boolean;
  me: boolean;
};

export type Profile = {
  id: string;
  displayName: string;
  bio?: string;
  avatarUrl?: string;
  memberSince: string;
  followers: number;
  following: number;
  publicItems: number;
  me: boolean;
  followedByMe: boolean;
};

export type CommentItem = {
  id: string;
  author?: Identity;
  body: string;
  createdAt: string;
  mine: boolean;
  canDelete: boolean;
};

export type BookmarkEntry = {
  type: ContentType;
  id: string;
  available: boolean;
  card?: ContentCard;
  savedAt: string;
};

export type NotificationItem = {
  id: string;
  type: NotificationType;
  actor?: Identity;
  targetType?: ContentType;
  targetId?: string;
  title?: string;
  excerpt?: string;
  read: boolean;
  createdAt: string;
};

export type ReportInput = { targetType: ReportTarget; targetId: string; reason: ReportReason; details?: string };

/** Where a public article or experience is read. */
export function contentHref(type: ContentType, id: string): string {
  return type === "ARTICLE" ? `/p/${id}` : `/x/${id}`;
}

/** Where a person's public profile is read. */
export function profileHref(id: string): string {
  return `/u/${id}`;
}
