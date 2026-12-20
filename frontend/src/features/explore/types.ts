/** Mirrors com.lifelab.explore.dto.* on the backend. Null fields are omitted by the server. */
export type ExperienceKind = "PLACE" | "ACTIVITY" | "TRIP";
export type ExperienceStatus = "WISHLIST" | "PLANNED" | "DONE";
export type Visibility = "PRIVATE" | "PUBLIC";

export const KIND_LABEL: Record<ExperienceKind, string> = { PLACE: "Place", ACTIVITY: "Activity", TRIP: "Trip" };

export const STATUS_LABEL: Record<ExperienceStatus, string> = {
  WISHLIST: "Wishlist",
  PLANNED: "Planned",
  DONE: "Visited",
};

/** Suggestions only: a category is free text. */
export const CATEGORY_SUGGESTIONS = ["City break", "Nature", "Food", "Culture", "Beach", "Hiking", "Road trip"];

export type ExperienceSummary = {
  id: string;
  title: string;
  kind: ExperienceKind;
  status: ExperienceStatus;
  location?: string;
  category?: string;
  startDate?: string;
  endDate?: string;
  rating?: number;
  favorite: boolean;
  visibility: Visibility;
  coverUrl?: string;
  updatedAt: string;
};

export type ExperienceImage = {
  id: string;
  url: string;
  caption?: string;
  cover: boolean;
  createdAt: string;
};

export type Author = { id: string; displayName: string; avatarUrl?: string };

export type Experience = Omit<ExperienceSummary, never> & {
  description?: string;
  tips?: string;
  latitude?: number;
  longitude?: number;
  version: number;
  createdAt: string;
  images: ExperienceImage[];
  author?: Author;
  mine: boolean;
};

/** Body of POST/PUT /experiences. A PUT is a full replacement, so absent optional fields are cleared. */
export type ExperienceInput = {
  title: string;
  kind?: ExperienceKind;
  status?: ExperienceStatus;
  description?: string;
  tips?: string;
  location?: string;
  category?: string;
  latitude?: number;
  longitude?: number;
  startDate?: string;
  endDate?: string;
  rating?: number;
  favorite?: boolean;
  visibility?: Visibility;
  version?: number;
};

export type ExperienceFilters = {
  status?: ExperienceStatus;
  kind?: ExperienceKind;
  category?: string;
  favorite?: boolean;
  visibility?: Visibility;
  q?: string;
  sort?: "updated" | "created" | "title" | "date" | "rating";
  dir?: "asc" | "desc";
  page?: number;
  size?: number;
};

export type ImageCreateInput = { fileId: string; caption?: string; cover?: boolean };
export type ImageUpdateInput = { caption?: string; cover?: boolean };

export type GalleryItem = {
  id: string;
  url: string;
  caption?: string;
  experienceId: string;
  experienceTitle: string;
  location?: string;
  createdAt: string;
};

export type CategoryCount = { category: string; count: number };

export type ExperienceStats = {
  total: number;
  wishlist: number;
  planned: number;
  done: number;
  favorites: number;
  visitedThisYear: number;
  photos: number;
  upcoming: ExperienceSummary[];
  recent: ExperienceSummary[];
  visitedPerMonth: { month: string; count: number }[];
  categories: CategoryCount[];
};
