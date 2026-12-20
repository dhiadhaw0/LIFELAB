import { api } from "@/lib/api/client";
import type { PageResponse } from "@/lib/api/types";
import { localToday } from "./format";
import type {
  Goal,
  GoalInput,
  GoalStatus,
  GoalSummary,
  GrowOverview,
  Habit,
  HabitInput,
  JournalEntry,
  JournalFilters,
  JournalInput,
  Milestone,
  MilestoneInput,
  MoodEntry,
  MoodInput,
  Objective,
  ObjectiveInput,
  WeekObjectives,
} from "./types";

/**
 * A full PUT body built from the goal as the server last returned it, with some fields changed. The progress is left out
 * on purpose: the server computes it from the steps, and an absent value leaves the hand-set figure as it was.
 */
export function toGoalInput(g: Goal, changes: Partial<GoalInput> = {}): GoalInput {
  return {
    title: g.title,
    description: g.description,
    category: g.category,
    targetDate: g.targetDate,
    version: g.version,
    ...changes,
  };
}

export function toHabitInput(h: Habit, changes: Partial<HabitInput> = {}): HabitInput {
  return { name: h.name, description: h.description, targetPerWeek: h.targetPerWeek, archived: h.archived, version: h.version, ...changes };
}

export function toJournalInput(e: JournalEntry, changes: Partial<JournalInput> = {}): JournalInput {
  return {
    kind: e.kind,
    title: e.title,
    content: e.content,
    entryDate: e.entryDate,
    minutes: e.minutes,
    version: e.version,
    ...changes,
  };
}

/** Habits, check-ins and the week view are about the user's own calendar day, so every call says what day that is. */
const today = () => ({ today: localToday() });

export const growApi = {
  overview: () => api.get<GrowOverview>("/grow/overview", { query: today() }),

  goals: (f: { status?: GoalStatus; page?: number; size?: number }) => api.get<PageResponse<GoalSummary>>("/goals", { query: { ...f } }),
  goal: (id: string) => api.get<Goal>(`/goals/${id}`),
  createGoal: (input: GoalInput) => api.post<Goal>("/goals", input),
  updateGoal: (id: string, input: GoalInput) => api.put<Goal>(`/goals/${id}`, input),
  setGoalStatus: (id: string, status: GoalStatus) => api.put<Goal>(`/goals/${id}/status`, { status }),
  deleteGoal: (id: string) => api.delete(`/goals/${id}`),
  addMilestone: (id: string, input: MilestoneInput) => api.post<Milestone>(`/goals/${id}/milestones`, input),
  updateMilestone: (id: string, mid: string, input: MilestoneInput) => api.put<Milestone>(`/goals/${id}/milestones/${mid}`, input),
  deleteMilestone: (id: string, mid: string) => api.delete(`/goals/${id}/milestones/${mid}`),

  objectives: (week: string) => api.get<WeekObjectives>("/objectives", { query: { week, ...today() } }),
  createObjective: (input: ObjectiveInput) => api.post<Objective>("/objectives", input),
  updateObjective: (id: string, input: ObjectiveInput) => api.put<Objective>(`/objectives/${id}`, input),
  deleteObjective: (id: string) => api.delete(`/objectives/${id}`),

  habits: (archived: boolean) => api.get<Habit[]>("/habits", { query: { archived, ...today() } }),
  createHabit: (input: HabitInput) => api.post<Habit>("/habits", input, { query: today() }),
  updateHabit: (id: string, input: HabitInput) => api.put<Habit>(`/habits/${id}`, input, { query: today() }),
  deleteHabit: (id: string) => api.delete(`/habits/${id}`),
  markHabit: (id: string, date: string) => api.post<Habit>(`/habits/${id}/logs`, { date }, { query: today() }),
  unmarkHabit: (id: string, date: string) => api.delete<Habit>(`/habits/${id}/logs/${date}`, undefined, { query: today() }),

  journal: (f: JournalFilters) => api.get<PageResponse<JournalEntry>>("/journal", { query: { ...f } }),
  createEntry: (input: JournalInput) => api.post<JournalEntry>("/journal", input),
  updateEntry: (id: string, input: JournalInput) => api.put<JournalEntry>(`/journal/${id}`, input),
  deleteEntry: (id: string) => api.delete(`/journal/${id}`),

  mood: (from: string, to: string) => api.get<MoodEntry[]>("/mood", { query: { from, to, ...today() } }),
  saveMood: (date: string, input: MoodInput) => api.put<MoodEntry>(`/mood/${date}`, input),
  deleteMood: (date: string) => api.delete(`/mood/${date}`),
};
