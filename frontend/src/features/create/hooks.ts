"use client";

import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { createApi, toProjectInput } from "./api";
import type { ImageInput, MaterialInput, Project, ProjectFilters, ProjectInput, ProjectStatus, StepInput } from "./types";

export const projectsKey = ["projects"] as const;
export const projectKey = (id: string) => ["project", id] as const;
export const galleryKey = ["project-gallery"] as const;

export function useProjects(filters: ProjectFilters) {
  return useQuery({
    queryKey: [...projectsKey, "list", filters],
    queryFn: () => createApi.list(filters),
    placeholderData: keepPreviousData,
  });
}

export function useProject(id: string) {
  return useQuery({ queryKey: projectKey(id), queryFn: () => createApi.get(id), retry: false, staleTime: 0 });
}

export function useProjectStats() {
  return useQuery({ queryKey: [...projectsKey, "stats"], queryFn: createApi.stats });
}

export function useProjectCategories() {
  return useQuery({ queryKey: [...projectsKey, "categories"], queryFn: createApi.categories });
}

export function useGallery(filters: { projectId?: string; finalOnly?: boolean; page?: number; size?: number }) {
  return useQuery({
    queryKey: [...galleryKey, filters],
    queryFn: () => createApi.gallery(filters),
    placeholderData: keepPreviousData,
  });
}

/** Everything that shows projects, counts, progress or photos is refreshed together after a change. */
function useRefresh() {
  const qc = useQueryClient();
  return () => {
    qc.invalidateQueries({ queryKey: projectsKey });
    qc.invalidateQueries({ queryKey: galleryKey });
  };
}

export function useCreateProject() {
  const qc = useQueryClient();
  const refresh = useRefresh();
  return useMutation({
    mutationFn: (input: ProjectInput) => createApi.create(input),
    onSuccess: (project) => {
      qc.setQueryData(projectKey(project.id), project);
      refresh();
    },
  });
}

/** Saves a full replacement of the project. The server returns the new version, which replaces the cached one. */
export function useUpdateProject(id: string) {
  const qc = useQueryClient();
  const refresh = useRefresh();
  return useMutation({
    mutationFn: (input: ProjectInput) => createApi.update(id, input),
    onSuccess: (project: Project) => {
      qc.setQueryData(projectKey(id), project);
      refresh();
    },
  });
}

export function useSetStatus(id: string) {
  const qc = useQueryClient();
  const refresh = useRefresh();
  return useMutation({
    mutationFn: (status: ProjectStatus) => createApi.setStatus(id, status),
    onSuccess: (project) => {
      qc.setQueryData(projectKey(id), project);
      refresh();
    },
  });
}

export function useDeleteProject() {
  const qc = useQueryClient();
  const refresh = useRefresh();
  return useMutation({
    mutationFn: (id: string) => createApi.remove(id),
    onSuccess: (_, id) => {
      qc.removeQueries({ queryKey: projectKey(id) });
      refresh();
    },
  });
}

/**
 * Steps, materials and photos change parts of the project (progress, status, cost), so the whole project is reloaded
 * rather than patched by hand.
 */
export function useProjectParts(id: string) {
  const qc = useQueryClient();
  const refresh = useRefresh();
  const done = () => {
    qc.invalidateQueries({ queryKey: projectKey(id) });
    refresh();
  };
  return {
    addStep: useMutation({ mutationFn: (i: StepInput) => createApi.addStep(id, i), onSuccess: done }),
    updateStep: useMutation({
      mutationFn: ({ stepId, input }: { stepId: string; input: StepInput }) => createApi.updateStep(id, stepId, input),
      onSuccess: done,
    }),
    deleteStep: useMutation({ mutationFn: (stepId: string) => createApi.deleteStep(id, stepId), onSuccess: done }),
    reorderSteps: useMutation({ mutationFn: (ids: string[]) => createApi.reorderSteps(id, ids), onSuccess: done }),

    addMaterial: useMutation({ mutationFn: (i: MaterialInput) => createApi.addMaterial(id, i), onSuccess: done }),
    updateMaterial: useMutation({
      mutationFn: ({ materialId, input }: { materialId: string; input: MaterialInput }) =>
        createApi.updateMaterial(id, materialId, input),
      onSuccess: done,
    }),
    deleteMaterial: useMutation({ mutationFn: (materialId: string) => createApi.deleteMaterial(id, materialId), onSuccess: done }),

    addImage: useMutation({
      mutationFn: async ({ file, input }: { file: File; input: ImageInput }) => {
        const uploaded = await createApi.uploadImage(file);
        return createApi.addImage(id, { ...input, fileId: uploaded.id });
      },
      onSuccess: done,
    }),
    updateImage: useMutation({
      mutationFn: ({ imageId, input }: { imageId: string; input: ImageInput }) => createApi.updateImage(id, imageId, input),
      onSuccess: done,
    }),
    deleteImage: useMutation({ mutationFn: (imageId: string) => createApi.deleteImage(id, imageId), onSuccess: done }),
  };
}

export { toProjectInput };
