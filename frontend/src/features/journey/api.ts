import { api } from "@/lib/api/client";
import type { PageResponse } from "@/lib/api/types";
import type { LifeMomentInput, Moment, Recap, TimelineFilters } from "./types";

/** A full PUT body built from the moment as the server last returned it, with some fields changed. */
export function toMomentInput(m: Moment, changes: Partial<LifeMomentInput> = {}): LifeMomentInput {
  return { title: m.title, note: m.detail, date: m.date, version: m.version, ...changes };
}

export const journeyApi = {
  timeline: (f: TimelineFilters) => api.get<PageResponse<Moment>>("/journey", { query: { ...f } }),
  recap: (year: number, month?: number) => api.get<Recap>("/journey/recap", { query: { year, month } }),
  createMoment: (input: LifeMomentInput) => api.post<Moment>("/journey/moments", input),
  updateMoment: (id: string, input: LifeMomentInput) => api.put<Moment>(`/journey/moments/${id}`, input),
  deleteMoment: (id: string) => api.delete(`/journey/moments/${id}`),
};
