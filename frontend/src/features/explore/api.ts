import { api } from "@/lib/api/client";
import type { PageResponse } from "@/lib/api/types";
import type {
  CategoryCount,
  Experience,
  ExperienceFilters,
  ExperienceImage,
  ExperienceInput,
  ExperienceStats,
  ExperienceStatus,
  ExperienceSummary,
  GalleryItem,
  ImageCreateInput,
  ImageUpdateInput,
  Visibility,
} from "./types";

export type UploadedFile = { id: string; url: string };

/**
 * A full PUT body built from the experience as the server last returned it, with some fields changed.
 * The server clears every optional field that is absent, so nothing may be dropped by accident.
 */
export function toExperienceInput(e: Experience, changes: Partial<ExperienceInput> = {}): ExperienceInput {
  return {
    title: e.title,
    kind: e.kind,
    status: e.status,
    description: e.description,
    tips: e.tips,
    location: e.location,
    category: e.category,
    latitude: e.latitude,
    longitude: e.longitude,
    startDate: e.startDate,
    endDate: e.endDate,
    rating: e.rating,
    favorite: e.favorite,
    visibility: e.visibility,
    version: e.version,
    ...changes,
  };
}

function uploadImage(file: File) {
  const form = new FormData();
  form.append("file", file);
  form.append("purpose", "EXPERIENCE_IMAGE");
  return api.post<UploadedFile>("/files", form);
}

export const exploreApi = {
  list: (f: ExperienceFilters) => api.get<PageResponse<ExperienceSummary>>("/experiences", { query: { ...f } }),
  get: (id: string) => api.get<Experience>(`/experiences/${id}`),
  create: (input: ExperienceInput) => api.post<Experience>("/experiences", input),
  update: (id: string, input: ExperienceInput) => api.put<Experience>(`/experiences/${id}`, input),
  remove: (id: string) => api.delete(`/experiences/${id}`),
  setStatus: (id: string, status: ExperienceStatus) => api.put<Experience>(`/experiences/${id}/status`, { status }),
  setVisibility: (id: string, visibility: Visibility) => api.put<Experience>(`/experiences/${id}/visibility`, { visibility }),
  setFavorite: (id: string, favorite: boolean) => api.put<Experience>(`/experiences/${id}/favorite`, { favorite }),
  stats: () => api.get<ExperienceStats>("/experiences/stats"),
  categories: () => api.get<CategoryCount[]>("/experiences/categories"),
  uploadImage,

  gallery: (f: { experienceId?: string; page?: number; size?: number }) =>
    api.get<PageResponse<GalleryItem>>("/experiences/gallery", { query: { ...f } }),

  addImage: (id: string, input: ImageCreateInput) => api.post<ExperienceImage>(`/experiences/${id}/images`, input),
  updateImage: (id: string, imageId: string, input: ImageUpdateInput) =>
    api.put<ExperienceImage>(`/experiences/${id}/images/${imageId}`, input),
  deleteImage: (id: string, imageId: string) => api.delete(`/experiences/${id}/images/${imageId}`),
};
