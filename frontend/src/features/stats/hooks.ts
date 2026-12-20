"use client";

import { useQuery } from "@tanstack/react-query";
import { statsApi } from "./api";

/** Counted from the modules' own data on every request, so it is never trusted from a cache. */
export function useStats() {
  return useQuery({ queryKey: ["stats"], queryFn: () => statsApi.overview(), staleTime: 0 });
}
