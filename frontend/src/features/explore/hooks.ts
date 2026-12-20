"use client";

import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { exploreApi } from "./api";
import type { Experience, ExperienceFilters, ExperienceInput, ExperienceStatus, ImageUpdateInput, Visibility } from "./types";

export const experiencesKey = ["experiences"] as const;
export const experienceKey = (id: string) => ["experience", id] as const;
export const exploreGalleryKey = ["experience-gallery"] as const;

export function useExperiences(filters: ExperienceFilters) {
  return useQuery({
    queryKey: [...experiencesKey, "list", filters],
    queryFn: () => exploreApi.list(filters),
    placeholderData: keepPreviousData,
  });
}

export function useExperience(id: string) {
  return useQuery({ queryKey: experienceKey(id), queryFn: () => exploreApi.get(id), retry: false, staleTime: 0 });
}

export function useExperienceStats() {
  return useQuery({ queryKey: [...experiencesKey, "stats"], queryFn: exploreApi.stats });
}

export function useExperienceCategories() {
  return useQuery({ queryKey: [...experiencesKey, "categories"], queryFn: exploreApi.categories });
}

export function useExploreGallery(filters: { experienceId?: string; page?: number; size?: number }) {
  return useQuery({
    queryKey: [...exploreGalleryKey, filters],
    queryFn: () => exploreApi.gallery(filters),
    placeholderData: keepPreviousData,
  });
}

/** Everything that shows experiences, counts or photos is refreshed together after a change. */
function useRefresh() {
  const qc = useQueryClient();
  return () => {
    qc.invalidateQueries({ queryKey: experiencesKey });
    qc.invalidateQueries({ queryKey: exploreGalleryKey });
  };
}

export function useCreateExperience() {
  const qc = useQueryClient();
  const refresh = useRefresh();
  return useMutation({
    mutationFn: (input: ExperienceInput) => exploreApi.create(input),
    onSuccess: (e) => {
      qc.setQueryData(experienceKey(e.id), e);
      refresh();
    },
  });
}

/** Saves a full replacement. The server returns the new version, which replaces the cached one. */
export function useUpdateExperience(id: string) {
  const qc = useQueryClient();
  const refresh = useRefresh();
  return useMutation({
    mutationFn: (input: ExperienceInput) => exploreApi.update(id, input),
    onSuccess: (e: Experience) => {
      qc.setQueryData(experienceKey(id), e);
      refresh();
    },
  });
}

/** Status, visibility and favourite are single-field changes that each return the whole experience. */
export function useQuickChanges(id: string) {
  const qc = useQueryClient();
  const refresh = useRefresh();
  const done = (e: Experience) => {
    qc.setQueryData(experienceKey(id), e);
    refresh();
  };
  return {
    setStatus: useMutation({ mutationFn: (s: ExperienceStatus) => exploreApi.setStatus(id, s), onSuccess: done }),
    setVisibility: useMutation({ mutationFn: (v: Visibility) => exploreApi.setVisibility(id, v), onSuccess: done }),
    setFavorite: useMutation({ mutationFn: (f: boolean) => exploreApi.setFavorite(id, f), onSuccess: done }),
  };
}

export function useDeleteExperience() {
  const qc = useQueryClient();
  const refresh = useRefresh();
  return useMutation({
    mutationFn: (id: string) => exploreApi.remove(id),
    onSuccess: (_, id) => {
      qc.removeQueries({ queryKey: experienceKey(id) });
      refresh();
    },
  });
}

/** Photos change the cover and the counts, so the whole experience is reloaded rather than patched by hand. */
export function useExperiencePhotos(id: string) {
  const qc = useQueryClient();
  const refresh = useRefresh();
  const done = () => {
    qc.invalidateQueries({ queryKey: experienceKey(id) });
    refresh();
  };
  return {
    addImage: useMutation({
      mutationFn: async ({ file, caption, cover }: { file: File; caption?: string; cover?: boolean }) => {
        const uploaded = await exploreApi.uploadImage(file);
        return exploreApi.addImage(id, { fileId: uploaded.id, caption, cover });
      },
      onSuccess: done,
    }),
    updateImage: useMutation({
      mutationFn: ({ imageId, input }: { imageId: string; input: ImageUpdateInput }) => exploreApi.updateImage(id, imageId, input),
      onSuccess: done,
    }),
    deleteImage: useMutation({ mutationFn: (imageId: string) => exploreApi.deleteImage(id, imageId), onSuccess: done }),
  };
}
