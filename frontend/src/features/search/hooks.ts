"use client";

import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { searchApi } from "./api";
import type { SearchModule } from "./types";

export const MIN_QUERY = 2;
export const SEARCH_PAGE_SIZE = 20;

/** Your own things change as you work, so a search is never served from a cached copy. */
export function useSearch(q: string, module: SearchModule | undefined, page: number) {
  return useQuery({
    queryKey: ["search", q, module ?? null, page],
    queryFn: () => searchApi.search(q, module, page, SEARCH_PAGE_SIZE),
    enabled: q.length >= MIN_QUERY,
    placeholderData: keepPreviousData,
    staleTime: 0,
  });
}
