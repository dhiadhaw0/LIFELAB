"use client";

import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { inspireApi } from "./api";
import { localToday } from "./format";
import type { ChallengeInput, ChallengeStatus, IdeaFilters, IdeaInput, IdeaStatus } from "./types";

/** Every Inspire query lives under this key, so one invalidation refreshes anything a change may have touched. */
export const inspireKey = ["inspire"] as const;

export function useIdeas(filters: IdeaFilters) {
  return useQuery({ queryKey: [...inspireKey, "ideas", filters], queryFn: () => inspireApi.ideas(filters), placeholderData: keepPreviousData });
}

export function useCatalog() {
  return useQuery({ queryKey: [...inspireKey, "catalog"], queryFn: inspireApi.catalog, staleTime: Infinity });
}

export function useChallenges(filters: { status?: ChallengeStatus; page?: number; size?: number }) {
  return useQuery({
    queryKey: [...inspireKey, "challenges", filters, localToday()],
    queryFn: () => inspireApi.challenges(filters),
    placeholderData: keepPreviousData,
    staleTime: 0,
  });
}

export function useChallenge(id: string) {
  return useQuery({ queryKey: [...inspireKey, "challenge", id, localToday()], queryFn: () => inspireApi.challenge(id), retry: false, staleTime: 0 });
}

function useRefresh() {
  const qc = useQueryClient();
  return () => qc.invalidateQueries({ queryKey: inspireKey });
}

export function useIdeaMutations() {
  const refresh = useRefresh();
  return {
    create: useMutation({ mutationFn: (i: IdeaInput) => inspireApi.createIdea(i), onSuccess: refresh }),
    update: useMutation({ mutationFn: ({ id, input }: { id: string; input: IdeaInput }) => inspireApi.updateIdea(id, input), onSuccess: refresh }),
    setStatus: useMutation({
      mutationFn: ({ id, status }: { id: string; status: IdeaStatus }) => inspireApi.setIdeaStatus(id, status),
      onSuccess: refresh,
    }),
    pin: useMutation({ mutationFn: ({ id, pinned }: { id: string; pinned: boolean }) => inspireApi.pinIdea(id, pinned), onSuccess: refresh }),
    remove: useMutation({ mutationFn: (id: string) => inspireApi.deleteIdea(id), onSuccess: refresh }),
  };
}

export function useChallengeMutations() {
  const refresh = useRefresh();
  return {
    start: useMutation({ mutationFn: (i: ChallengeInput) => inspireApi.startChallenge(i), onSuccess: refresh }),
    markDay: useMutation({
      mutationFn: ({ id, day, note }: { id: string; day: number; note?: string }) => inspireApi.markDay(id, day, note),
      onSuccess: refresh,
    }),
    unmarkDay: useMutation({ mutationFn: ({ id, day }: { id: string; day: number }) => inspireApi.unmarkDay(id, day), onSuccess: refresh }),
    setStatus: useMutation({
      mutationFn: ({ id, status }: { id: string; status: ChallengeStatus }) => inspireApi.setChallengeStatus(id, status),
      onSuccess: refresh,
    }),
    remove: useMutation({ mutationFn: (id: string) => inspireApi.deleteChallenge(id), onSuccess: refresh }),
  };
}
