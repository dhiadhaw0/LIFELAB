/** Mirrors com.lifelab.grow.dto.* on the backend. Null fields are omitted by the server. Everything here is private. */
export type GoalStatus = "ACTIVE" | "ACHIEVED" | "PAUSED" | "LET_GO";
export type JournalKind = "REFLECTION" | "GRATITUDE" | "ACHIEVEMENT" | "ACTIVITY";

export const GOAL_STATUS_LABEL: Record<GoalStatus, string> = {
  ACTIVE: "In focus",
  ACHIEVED: "Achieved",
  PAUSED: "On pause",
  LET_GO: "Let go",
};

export const JOURNAL_KIND_LABEL: Record<JournalKind, string> = {
  REFLECTION: "Reflection",
  GRATITUDE: "Gratitude",
  ACHIEVEMENT: "Achievement",
  ACTIVITY: "Activity",
};

export const JOURNAL_KIND_HINT: Record<JournalKind, string> = {
  REFLECTION: "A thought about your day, a decision, a feeling.",
  GRATITUDE: "Something you are thankful for.",
  ACHIEVEMENT: "Something you did today, however small.",
  ACTIVITY: "Something you did to learn or grow: a course, a practice, a workout.",
};

/** 1 to 5, in words that describe a day rather than judge it. */
export const MOOD_LABEL: Record<number, string> = { 1: "Tough", 2: "Low", 3: "Okay", 4: "Good", 5: "Great" };
export const ENERGY_LABEL: Record<number, string> = { 1: "Drained", 2: "Low", 3: "Steady", 4: "Good", 5: "Full" };

export const CATEGORY_SUGGESTIONS = ["Health", "Learning", "Career", "Relationships", "Creativity", "Finance", "Home"];

export type Milestone = { id: string; position: number; title: string; done: boolean; doneAt?: string };

export type GoalSummary = {
  id: string;
  title: string;
  category?: string;
  status: GoalStatus;
  targetDate?: string;
  achievedOn?: string;
  progressPercent: number;
  milestoneCount: number;
  milestonesDone: number;
  updatedAt: string;
};

export type Goal = Omit<GoalSummary, "milestoneCount" | "milestonesDone"> & {
  description?: string;
  version: number;
  createdAt: string;
  milestones: Milestone[];
};

/** Body of POST/PUT /goals. A PUT is a full replacement, so absent optional fields are cleared. */
export type GoalInput = {
  title: string;
  description?: string;
  category?: string;
  targetDate?: string;
  progressPercent?: number;
  version?: number;
};

export type MilestoneInput = { title: string; done?: boolean };

export type Objective = { id: string; weekStart: string; title: string; done: boolean; goalId?: string; goalTitle?: string };
export type WeekObjectives = { weekStart: string; weekEnd: string; done: number; total: number; items: Objective[] };
export type ObjectiveInput = { title: string; weekStart?: string; goalId?: string; done?: boolean };

export type Habit = {
  id: string;
  name: string;
  description?: string;
  targetPerWeek: number;
  archived: boolean;
  version: number;
  createdAt: string;
  doneToday: boolean;
  weekCount: number;
  currentStreak: number;
  last30Count: number;
  doneDates: string[];
};

export type HabitInput = { name: string; description?: string; targetPerWeek?: number; archived?: boolean; version?: number };

export type JournalEntry = {
  id: string;
  kind: JournalKind;
  title?: string;
  content: string;
  entryDate: string;
  minutes?: number;
  version: number;
  createdAt: string;
  updatedAt: string;
};

export type JournalInput = {
  kind: JournalKind;
  title?: string;
  content: string;
  entryDate?: string;
  minutes?: number;
  version?: number;
};

export type JournalFilters = { kind?: JournalKind; q?: string; from?: string; to?: string; page?: number; size?: number };

export type MoodEntry = { date: string; mood: number; energy?: number; note?: string };
export type MoodInput = { mood: number; energy?: number; note?: string };

export type GrowOverview = {
  activeGoals: number;
  achievedThisYear: number;
  topGoals: GoalSummary[];
  activeHabits: number;
  habitsDoneToday: number;
  weekObjectivesDone: number;
  weekObjectivesTotal: number;
  todayMood?: MoodEntry;
  moodAverage30?: number;
  recentMood: MoodEntry[];
  entriesThisMonth: Record<JournalKind, number>;
};
