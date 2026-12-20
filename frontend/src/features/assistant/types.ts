/** Mirrors com.lifelab.assistant.dto.* on the backend. */
export type AssistantTask = "IMPROVE_WRITING" | "EXPAND_IDEA" | "REFLECTION_PROMPTS" | "CHALLENGE_IDEAS";

export type AssistantStatus = {
  available: boolean;
  /** Who would receive the text. */
  provider: string;
  maxInputChars: number;
  dailyLimit: number;
  usedToday: number;
  tasks: AssistantTask[];
};

export type SuggestionRequest = { task: AssistantTask; text: string; consent: boolean };
export type Suggestion = { task: AssistantTask; reply: string; usedToday: number; dailyLimit: number };

export const TASK_INFO: Record<AssistantTask, { label: string; hint: string; placeholder: string }> = {
  IMPROVE_WRITING: {
    label: "Improve my writing",
    hint: "Three kind, specific suggestions that keep your voice.",
    placeholder: "Paste a paragraph you are working on",
  },
  EXPAND_IDEA: {
    label: "Develop an idea",
    hint: "Three directions it could take, and a first step.",
    placeholder: "Describe the idea in a few lines",
  },
  REFLECTION_PROMPTS: {
    label: "Questions to reflect on",
    hint: "Open questions inspired by what you wrote. No advice.",
    placeholder: "Paste something you wrote, or describe how things are",
  },
  CHALLENGE_IDEAS: {
    label: "Challenge ideas",
    hint: "Small challenges of a few days, inspired by your text.",
    placeholder: "A theme or a skill you would like to practise",
  },
};

export type Verdict = { ok: true } | { ok: false; reason: string };

/** Whether a request may be sent. The server checks everything again; this only keeps the button honest. */
export function canSend(s: { text: string; consent: boolean; maxInputChars: number; remaining: number }): Verdict {
  const length = s.text.trim().length;
  if (length === 0) return { ok: false, reason: "Write or paste some text first." };
  if (length > s.maxInputChars) return { ok: false, reason: `Send at most ${s.maxInputChars} characters at a time.` };
  if (s.remaining <= 0) return { ok: false, reason: "You have used today's allowance. It starts again at midnight (UTC)." };
  if (!s.consent) return { ok: false, reason: "Tick the box to agree to send this text." };
  return { ok: true };
}
