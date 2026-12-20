/** Mirrors com.lifelab.create.dto.* on the backend. Null fields are omitted by the server. */
export type ProjectStatus = "PLANNED" | "IN_PROGRESS" | "PAUSED" | "COMPLETED";
export type Difficulty = "BEGINNER" | "INTERMEDIATE" | "ADVANCED";
export type MaterialKind = "MATERIAL" | "TOOL";

export const STATUS_LABEL: Record<ProjectStatus, string> = {
  PLANNED: "Planned",
  IN_PROGRESS: "In progress",
  PAUSED: "Paused",
  COMPLETED: "Completed",
};

export const DIFFICULTY_LABEL: Record<Difficulty, string> = {
  BEGINNER: "Beginner",
  INTERMEDIATE: "Intermediate",
  ADVANCED: "Advanced",
};

/** Suggestions only: a category is free text. */
export const CATEGORY_SUGGESTIONS = [
  "Woodworking",
  "Painting",
  "Ceramics",
  "Handmade objects",
  "Drawing",
  "Photography",
  "Home decoration",
];

export type ProjectSummary = {
  id: string;
  title: string;
  category?: string;
  status: ProjectStatus;
  difficulty?: Difficulty;
  progressPercent: number;
  coverUrl?: string;
  startDate?: string;
  targetDate?: string;
  completedOn?: string;
  stepCount: number;
  stepsDone: number;
  updatedAt: string;
};

export type Step = {
  id: string;
  position: number;
  title: string;
  description?: string;
  done: boolean;
  doneAt?: string;
  createdAt: string;
};

export type Material = {
  id: string;
  kind: MaterialKind;
  name: string;
  quantity?: string;
  cost?: number;
  acquired: boolean;
};

export type ProjectImage = {
  id: string;
  url: string;
  caption?: string;
  stepId?: string;
  finalPhoto: boolean;
  createdAt: string;
};

export type Project = Omit<ProjectSummary, "stepCount" | "stepsDone"> & {
  description?: string;
  estimatedBudget?: number;
  budgetCurrency: string;
  materialsCost: number;
  notes?: string;
  finalResult?: string;
  version: number;
  createdAt: string;
  steps: Step[];
  materials: Material[];
  images: ProjectImage[];
};

/** Body of POST/PUT /projects. A PUT is a full replacement, so absent optional fields are cleared. */
export type ProjectInput = {
  title: string;
  description?: string;
  category?: string;
  status?: ProjectStatus;
  difficulty?: Difficulty;
  progressPercent?: number;
  startDate?: string;
  targetDate?: string;
  completedOn?: string;
  estimatedBudget?: number;
  budgetCurrency?: string;
  notes?: string;
  finalResult?: string;
  coverFileId?: string;
  version?: number;
};

export type ProjectFilters = {
  status?: ProjectStatus;
  category?: string;
  difficulty?: Difficulty;
  q?: string;
  sort?: "updated" | "created" | "title" | "target" | "progress";
  dir?: "asc" | "desc";
  page?: number;
  size?: number;
};

export type StepInput = { title: string; description?: string; done?: boolean };
export type MaterialInput = { kind: MaterialKind; name: string; quantity?: string; cost?: number; acquired?: boolean };
export type ImageInput = { caption?: string; stepId?: string; finalPhoto?: boolean };

export type GalleryItem = {
  id: string;
  url: string;
  caption?: string;
  finalPhoto: boolean;
  projectId: string;
  projectTitle: string;
  stepId?: string;
  createdAt: string;
};

export type CategoryCount = { category: string; count: number };

export type ProjectStats = {
  total: number;
  planned: number;
  inProgress: number;
  paused: number;
  completed: number;
  completedThisYear: number;
  photos: number;
  active: ProjectSummary[];
  completedPerMonth: { month: string; count: number }[];
  categories: CategoryCount[];
};
