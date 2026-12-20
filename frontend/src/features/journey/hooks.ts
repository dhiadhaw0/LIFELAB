"use client";

import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { journeyApi } from "./api";
import type { LifeMomentInput, TimelineFilters } from "./types";

/** Every Journey query lives under this key, so one invalidation refreshes the timeline and the recaps together. */
export const journeyKey = ["journey"] as const;

// The timeline is made from the other modules' data, which changes elsewhere: never trust a cached copy.
export function useTimeline(filters: TimelineFilters) {
  return useQuery({
    queryKey: [...journeyKey, "timeline", filters],
    queryFn: () => journeyApi.timeline(filters),
    placeholderData: keepPreviousData,
    staleTime: 0,
  });
}

export function useRecap(year: number, month?: number) {
  return useQuery({
    queryKey: [...journeyKey, "recap", year, month ?? null],
    queryFn: () => journeyApi.recap(year, month),
    placeholderData: keepPreviousData,
    staleTime: 0,
  });
}

export function useMomentMutations() {
  const client = useQueryClient();
  const refresh = () => client.invalidateQueries({ queryKey: journeyKey });
  return {
    create: useMutation({ mutationFn: (i: LifeMomentInput) => journeyApi.createMoment(i), onSuccess: refresh }),
    update: useMutation({
      mutationFn: ({ id, input }: { id: string; input: LifeMomentInput }) => journeyApi.updateMoment(id, input),
      onSuccess: refresh,
    }),
    remove: useMutation({ mutationFn: (id: string) => journeyApi.deleteMoment(id), onSuccess: refresh }),
  };
}
