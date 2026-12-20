/** Mirrors com.lifelab.inspire.dto.* on the backend. Null fields are omitted from the JSON. */
export type IdeaArea = "WRITE" | "READ" | "CREATE" | "EXPLORE" | "GROW";
export type IdeaStatus = "NEW" | "EXPLORING" | "DONE" | "SHELVED";
export type ChallengeStatus = "ACTIVE" | "COMPLETED" | "LET_GO";

export const AREA_LABEL: Record<IdeaArea, string> = {
  WRITE: "Write",
  READ: "Read",
  CREATE: "Create",
  EXPLORE: "Explore",
  GROW: "Grow",
};
export const AREAS = Object.keys(AREA_LABEL) as IdeaArea[];

export const IDEA_STATUS_LABEL: Record<IdeaStatus, string> = {
  NEW: "New",
  EXPLORING: "Exploring",
  DONE: "Made real",
  SHELVED: "On the shelf",
};
export const IDEA_STATUSES = Object.keys(IDEA_STATUS_LABEL) as IdeaStatus[];

export const CHALLENGE_STATUS_LABEL: Record<ChallengeStatus, string> = {
  ACTIVE: "Going",
  COMPLETED: "Completed",
  LET_GO: "Let go",
};

export type Idea = {
  id: string;
  title: string;
  note?: string;
  area?: IdeaArea;
  status: IdeaStatus;
  pinned: boolean;
  version: number;
  createdAt: string;
  updatedAt: string;
};

export type IdeaInput = {
  title: string;
  note?: string;
  area?: IdeaArea;
  status?: IdeaStatus;
  pinned?: boolean;
  /** Required on update. */
  version?: number;
};

export type IdeaFilters = { status?: IdeaStatus; area?: IdeaArea; q?: string; page?: number; size?: number };

export type CatalogEntry = {
  key: string;
  title: string;
  description: string;
  area: IdeaArea;
  totalDays: number;
  prompts: string[];
};

export type ChallengeSummary = {
  id: string;
  title: string;
  area?: IdeaArea;
  status: ChallengeStatus;
  totalDays: number;
  doneDays: number;
  startDate: string;
  completedOn?: string;
};

export type ChallengeDay = {
  number: number;
  date: string;
  prompt?: string;
  done: boolean;
  doneOn?: string;
  note?: string;
  /** The day has come (done days are always unlocked). */
  unlocked: boolean;
};

export type Challenge = {
  id: string;
  title: string;
  description?: string;
  area?: IdeaArea;
  catalogKey?: string;
  status: ChallengeStatus;
  totalDays: number;
  doneDays: number;
  startDate: string;
  completedOn?: string;
  /** Which day of the challenge the caller's today is: 0 or less before the start, above totalDays after the end. */
  todayNumber: number;
  version: number;
  days: ChallengeDay[];
};

export type ChallengeInput = {
  catalogKey?: string;
  title?: string;
  description?: string;
  area?: IdeaArea;
  totalDays?: number;
  startDate?: string;
  today?: string;
};
