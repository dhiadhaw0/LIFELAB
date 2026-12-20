import { api } from "@/lib/api/client";
import type { PageResponse } from "@/lib/api/types";
import type { SearchModule, SearchResult } from "./types";

export const searchApi = {
  search: (q: string, module: SearchModule | undefined, page: number, size: number) =>
    api.get<PageResponse<SearchResult>>("/search", { query: { q, module, page, size } }),
};
