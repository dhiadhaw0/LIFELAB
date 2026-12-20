import { api } from "@/lib/api/client";
import type { AssistantStatus, Suggestion, SuggestionRequest } from "./types";

export const assistantApi = {
  status: () => api.get<AssistantStatus>("/assistant/status"),
  suggest: (input: SuggestionRequest) => api.post<Suggestion>("/assistant/suggestions", input),
};
