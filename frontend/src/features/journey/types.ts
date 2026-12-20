/** Mirrors com.lifelab.journey.dto.* and com.lifelab.common.journey.MomentKind on the backend. Null fields are omitted by the server. */
export type MomentKind =
  | "ARTICLE_PUBLISHED"
  | "BOOK_FINISHED"
  | "PROJECT_COMPLETED"
  | "EXPERIENCE_VISITED"
  | "GOAL_ACHIEVED"
  | "WIN_NOTED"
  | "LIFE_MOMENT";

export type MomentModule = "WRITE" | "READ" | "CREATE" | "EXPLORE" | "GROW" | "JOURNEY";

export const MOMENT_KIND_LABEL: Record<MomentKind, string> = {
  ARTICLE_PUBLISHED: "Article published",
  BOOK_FINISHED: "Book finished",
  PROJECT_COMPLETED: "Project completed",
  EXPERIENCE_VISITED: "Experience lived",
  GOAL_ACHIEVED: "Goal achieved",
  WIN_NOTED: "Small win",
  LIFE_MOMENT: "Life moment",
};

export const MODULE_LABEL: Record<MomentModule, string> = {
  WRITE: "Write",
  READ: "Read",
  CREATE: "Create",
  EXPLORE: "Explore",
  GROW: "Grow",
  JOURNEY: "My moments",
};

/** Where each milestone can be opened. A life moment is edited on the timeline itself. */
export function momentHref(m: Pick<Moment, "kind" | "id">): string | undefined {
  switch (m.kind) {
    case "ARTICLE_PUBLISHED":
      return `/p/${m.id}`;
    case "BOOK_FINISHED":
      return `/read/${m.id}`;
    case "PROJECT_COMPLETED":
      return `/create/${m.id}`;
    case "EXPERIENCE_VISITED":
      return `/explore/${m.id}`;
    case "GOAL_ACHIEVED":
      return `/grow/goals/${m.id}`;
    case "WIN_NOTED":
      return "/grow/journal";
    default:
      return undefined;
  }
}

/** `id` is the id of the article, book, project... the moment is about. `version` only exists for a life moment. */
export type Moment = {
  kind: MomentKind;
  module: MomentModule;
  id: string;
  date: string;
  title: string;
  detail?: string;
  version?: number;
};

/** Body of POST/PUT /journey/moments. A PUT is a full replacement, so an absent note is cleared. */
export type LifeMomentInput = { title: string; note?: string; date: string; version?: number };

export type TimelineFilters = { module?: MomentModule; from?: string; to?: string; page?: number; size?: number };

export type Recap = {
  year: number;
  month?: number;
  from: string;
  to: string;
  total: number;
  activeDays: number;
  byKind: { kind: MomentKind; module: MomentModule; count: number }[];
  months: { month: string; count: number }[];
  highlights: Moment[];
};
