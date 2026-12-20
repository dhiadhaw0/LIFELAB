import { api } from "@/lib/api/client";
import type { PageResponse } from "@/lib/api/types";
import type {
  CategoryCount,
  GalleryItem,
  ImageInput,
  MaterialInput,
  Material,
  Project,
  ProjectFilters,
  ProjectImage,
  ProjectInput,
  ProjectStats,
  ProjectStatus,
  ProjectSummary,
  Step,
  StepInput,
} from "./types";

export type UploadedFile = { id: string; url: string };

export function fileIdFromUrl(url: string | undefined): string | undefined {
  return url ? url.split("/").pop() : undefined;
}

/**
 * A full PUT body built from the project as the server last returned it, with some fields changed.
 * The server clears every optional field that is absent, so nothing may be dropped by accident.
 * `progressPercent` is left out: the server derives it from the steps, and only reads it for a started project without any.
 */
export function toProjectInput(project: Project, changes: Partial<ProjectInput> = {}): ProjectInput {
  return {
    title: project.title,
    description: project.description,
    category: project.category,
    status: project.status,
    difficulty: project.difficulty,
    startDate: project.startDate,
    targetDate: project.targetDate,
    completedOn: project.completedOn,
    estimatedBudget: project.estimatedBudget,
    budgetCurrency: project.budgetCurrency,
    notes: project.notes,
    finalResult: project.finalResult,
    coverFileId: fileIdFromUrl(project.coverUrl),
    version: project.version,
    ...changes,
  };
}

function upload(purpose: "PROJECT_COVER" | "PROJECT_IMAGE") {
  return (file: File) => {
    const form = new FormData();
    form.append("file", file);
    form.append("purpose", purpose);
    return api.post<UploadedFile>("/files", form);
  };
}

export const createApi = {
  list: (f: ProjectFilters) => api.get<PageResponse<ProjectSummary>>("/projects", { query: { ...f } }),
  get: (id: string) => api.get<Project>(`/projects/${id}`),
  create: (input: ProjectInput) => api.post<Project>("/projects", input),
  update: (id: string, input: ProjectInput) => api.put<Project>(`/projects/${id}`, input),
  remove: (id: string) => api.delete(`/projects/${id}`),
  setStatus: (id: string, status: ProjectStatus) => api.put<Project>(`/projects/${id}/status`, { status }),
  stats: () => api.get<ProjectStats>("/projects/stats"),
  categories: () => api.get<CategoryCount[]>("/projects/categories"),
  uploadCover: upload("PROJECT_COVER"),
  uploadImage: upload("PROJECT_IMAGE"),

  gallery: (f: { projectId?: string; finalOnly?: boolean; page?: number; size?: number }) =>
    api.get<PageResponse<GalleryItem>>("/projects/gallery", { query: { ...f } }),

  addStep: (id: string, input: StepInput) => api.post<Step>(`/projects/${id}/steps`, input),
  updateStep: (id: string, stepId: string, input: StepInput) => api.put<Step>(`/projects/${id}/steps/${stepId}`, input),
  deleteStep: (id: string, stepId: string) => api.delete(`/projects/${id}/steps/${stepId}`),
  reorderSteps: (id: string, stepIds: string[]) => api.put<Step[]>(`/projects/${id}/steps/order`, { stepIds }),

  addMaterial: (id: string, input: MaterialInput) => api.post<Material>(`/projects/${id}/materials`, input),
  updateMaterial: (id: string, materialId: string, input: MaterialInput) =>
    api.put<Material>(`/projects/${id}/materials/${materialId}`, input),
  deleteMaterial: (id: string, materialId: string) => api.delete(`/projects/${id}/materials/${materialId}`),

  addImage: (id: string, input: ImageInput & { fileId: string }) => api.post<ProjectImage>(`/projects/${id}/images`, input),
  updateImage: (id: string, imageId: string, input: ImageInput) => api.put<ProjectImage>(`/projects/${id}/images/${imageId}`, input),
  deleteImage: (id: string, imageId: string) => api.delete(`/projects/${id}/images/${imageId}`),
};
