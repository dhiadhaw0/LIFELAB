"use client";

import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { growApi } from "./api";
import { addDays, localToday } from "./format";
import type { GoalInput, GoalStatus, HabitInput, JournalFilters, JournalInput, MilestoneInput, MoodInput, ObjectiveInput } from "./types";

/** Every Grow query lives under this key, so one invalidation refreshes anything a change may have touched. */
export const growKey = ["grow"] as const;

export function useGrowOverview() {
  return useQuery({ queryKey: [...growKey, "overview", localToday()], queryFn: growApi.overview });
}

export function useGoals(filters: { status?: GoalStatus; page?: number; size?: number }) {
  return useQuery({
    queryKey: [...growKey, "goals", filters],
    queryFn: () => growApi.goals(filters),
    placeholderData: keepPreviousData,
  });
}

export function useGoal(id: string) {
  return useQuery({ queryKey: [...growKey, "goal", id], queryFn: () => growApi.goal(id), retry: false, staleTime: 0 });
}

export function useWeekObjectives(week: string) {
  return useQuery({ queryKey: [...growKey, "objectives", week, localToday()], queryFn: () => growApi.objectives(week) });
}

export function useHabits(archived = false) {
  return useQuery({ queryKey: [...growKey, "habits", archived, localToday()], queryFn: () => growApi.habits(archived) });
}

export function useJournal(filters: JournalFilters) {
  return useQuery({
    queryKey: [...growKey, "journal", filters],
    queryFn: () => growApi.journal(filters),
    placeholderData: keepPreviousData,
  });
}

/** The check-ins of the last `days` days up to the user's today. */
export function useMood(days = 30) {
  const today = localToday();
  return useQuery({ queryKey: [...growKey, "mood", today, days], queryFn: () => growApi.mood(addDays(today, -(days - 1)), today) });
}

function useRefresh() {
  const qc = useQueryClient();
  return () => qc.invalidateQueries({ queryKey: growKey });
}

export function useGoalMutations() {
  const refresh = useRefresh();
  return {
    create: useMutation({ mutationFn: (i: GoalInput) => growApi.createGoal(i), onSuccess: refresh }),
    update: useMutation({ mutationFn: ({ id, input }: { id: string; input: GoalInput }) => growApi.updateGoal(id, input), onSuccess: refresh }),
    setStatus: useMutation({
      mutationFn: ({ id, status }: { id: string; status: GoalStatus }) => growApi.setGoalStatus(id, status),
      onSuccess: refresh,
    }),
    remove: useMutation({ mutationFn: (id: string) => growApi.deleteGoal(id), onSuccess: refresh }),
    addMilestone: useMutation({
      mutationFn: ({ id, input }: { id: string; input: MilestoneInput }) => growApi.addMilestone(id, input),
      onSuccess: refresh,
    }),
    updateMilestone: useMutation({
      mutationFn: ({ id, mid, input }: { id: string; mid: string; input: MilestoneInput }) => growApi.updateMilestone(id, mid, input),
      onSuccess: refresh,
    }),
    deleteMilestone: useMutation({
      mutationFn: ({ id, mid }: { id: string; mid: string }) => growApi.deleteMilestone(id, mid),
      onSuccess: refresh,
    }),
  };
}

export function useObjectiveMutations() {
  const refresh = useRefresh();
  return {
    create: useMutation({ mutationFn: (i: ObjectiveInput) => growApi.createObjective(i), onSuccess: refresh }),
    update: useMutation({
      mutationFn: ({ id, input }: { id: string; input: ObjectiveInput }) => growApi.updateObjective(id, input),
      onSuccess: refresh,
    }),
    remove: useMutation({ mutationFn: (id: string) => growApi.deleteObjective(id), onSuccess: refresh }),
  };
}

export function useHabitMutations() {
  const refresh = useRefresh();
  return {
    create: useMutation({ mutationFn: (i: HabitInput) => growApi.createHabit(i), onSuccess: refresh }),
    update: useMutation({ mutationFn: ({ id, input }: { id: string; input: HabitInput }) => growApi.updateHabit(id, input), onSuccess: refresh }),
    remove: useMutation({ mutationFn: (id: string) => growApi.deleteHabit(id), onSuccess: refresh }),
    mark: useMutation({ mutationFn: ({ id, date }: { id: string; date: string }) => growApi.markHabit(id, date), onSuccess: refresh }),
    unmark: useMutation({ mutationFn: ({ id, date }: { id: string; date: string }) => growApi.unmarkHabit(id, date), onSuccess: refresh }),
  };
}

export function useJournalMutations() {
  const refresh = useRefresh();
  return {
    create: useMutation({ mutationFn: (i: JournalInput) => growApi.createEntry(i), onSuccess: refresh }),
    update: useMutation({ mutationFn: ({ id, input }: { id: string; input: JournalInput }) => growApi.updateEntry(id, input), onSuccess: refresh }),
    remove: useMutation({ mutationFn: (id: string) => growApi.deleteEntry(id), onSuccess: refresh }),
  };
}

export function useMoodMutations() {
  const refresh = useRefresh();
  return {
    save: useMutation({ mutationFn: ({ date, input }: { date: string; input: MoodInput }) => growApi.saveMood(date, input), onSuccess: refresh }),
    remove: useMutation({ mutationFn: (date: string) => growApi.deleteMood(date), onSuccess: refresh }),
  };
}
