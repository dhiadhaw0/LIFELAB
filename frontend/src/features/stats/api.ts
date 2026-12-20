import { api } from "@/lib/api/client";
import type { StatsResponse } from "./types";

export const statsApi = { overview: () => api.get<StatsResponse>("/stats") };
