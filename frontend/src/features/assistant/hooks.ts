"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { assistantApi } from "./api";
import type { SuggestionRequest } from "./types";

export const assistantKey = ["assistant"] as const;

export function useAssistantStatus() {
  return useQuery({ queryKey: [...assistantKey, "status"], queryFn: assistantApi.status, staleTime: 0 });
}

export function useSuggest() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (input: SuggestionRequest) => assistantApi.suggest(input),
    onSettled: () => qc.invalidateQueries({ queryKey: assistantKey }),
  });
}
