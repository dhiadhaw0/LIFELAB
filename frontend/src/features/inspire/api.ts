import { api } from "@/lib/api/client";
import type { PageResponse } from "@/lib/api/types";
import { localToday } from "./format";
import type {
  CatalogEntry,
  Challenge,
  ChallengeInput,
  ChallengeStatus,
  ChallengeSummary,
  Idea,
  IdeaFilters,
  IdeaInput,
  IdeaStatus,
} from "./types";

/** A full PUT body built from the idea as the server last returned it, with some fields changed. */
export function toIdeaInput(i: Idea, changes: Partial<IdeaInput> = {}): IdeaInput {
  return { title: i.title, note: i.note, area: i.area, version: i.version, ...changes };
}

/** Challenges are counted in the user's own calendar days, so every call says what day that is. */
const today = () => ({ today: localToday() });

export const inspireApi = {
  ideas: (f: IdeaFilters) => api.get<PageResponse<Idea>>("/ideas", { query: { ...f } }),
  createIdea: (input: IdeaInput) => api.post<Idea>("/ideas", input),
  updateIdea: (id: string, input: IdeaInput) => api.put<Idea>(`/ideas/${id}`, input),
  setIdeaStatus: (id: string, status: IdeaStatus) => api.put<Idea>(`/ideas/${id}/status`, { status }),
  pinIdea: (id: string, pinned: boolean) => api.put<Idea>(`/ideas/${id}/pin`, { pinned }),
  deleteIdea: (id: string) => api.delete(`/ideas/${id}`),

  catalog: () => api.get<CatalogEntry[]>("/challenges/catalog"),
  challenges: (f: { status?: ChallengeStatus; page?: number; size?: number }) =>
    api.get<PageResponse<ChallengeSummary>>("/challenges", { query: { ...f } }),
  challenge: (id: string) => api.get<Challenge>(`/challenges/${id}`, { query: today() }),
  startChallenge: (input: ChallengeInput) => api.post<Challenge>("/challenges", { ...today(), ...input }),
  markDay: (id: string, n: number, note?: string) => api.put<Challenge>(`/challenges/${id}/days/${n}`, { note, ...today() }),
  unmarkDay: (id: string, n: number) => api.delete<Challenge>(`/challenges/${id}/days/${n}`, undefined, { query: today() }),
  setChallengeStatus: (id: string, status: ChallengeStatus) => api.put<Challenge>(`/challenges/${id}/status`, { status, ...today() }),
  deleteChallenge: (id: string) => api.delete(`/challenges/${id}`),
};
