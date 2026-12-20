/** Mirrors com.lifelab.search.dto.SearchResult and common.search.SearchKind on the backend. Null fields are omitted. */
export type SearchModule = "WRITE" | "READ" | "CREATE" | "EXPLORE" | "GROW" | "INSPIRE";
export type SearchKind =
  | "ARTICLE"
  | "JOURNAL_ENTRY"
  | "BOOK"
  | "NOTE"
  | "QUOTE"
  | "LINK"
  | "PROJECT"
  | "EXPERIENCE"
  | "GOAL"
  | "GROW_ENTRY"
  | "IDEA"
  | "CHALLENGE";

export type SearchResult = {
  module: SearchModule;
  kind: SearchKind;
  id: string;
  /** The book a note or a quote is read in. */
  parentId?: string;
  title: string;
  snippet?: string;
  updatedAt: string;
  titleMatch: boolean;
};

export const SEARCH_MODULE_LABEL: Record<SearchModule, string> = {
  WRITE: "Write",
  READ: "Read",
  CREATE: "Create",
  EXPLORE: "Explore",
  GROW: "Grow",
  INSPIRE: "Inspire",
};

export const SEARCH_KIND_LABEL: Record<SearchKind, string> = {
  ARTICLE: "Article",
  JOURNAL_ENTRY: "Journal entry",
  BOOK: "Book",
  NOTE: "Note",
  QUOTE: "Quote",
  LINK: "Saved link",
  PROJECT: "Project",
  EXPERIENCE: "Experience",
  GOAL: "Goal",
  GROW_ENTRY: "Reflection",
  IDEA: "Idea",
  CHALLENGE: "Challenge",
};

/** Where each result is opened in the app. Everything found is the searcher's own, so it opens in its module. */
export function resultHref(r: Pick<SearchResult, "kind" | "id" | "parentId">): string {
  switch (r.kind) {
    case "ARTICLE":
    case "JOURNAL_ENTRY":
      return `/write/${r.id}`;
    case "BOOK":
      return `/read/${r.id}`;
    case "NOTE":
    case "QUOTE":
      return `/read/${r.parentId ?? r.id}`;
    case "LINK":
      return "/read/links";
    case "PROJECT":
      return `/create/${r.id}`;
    case "EXPERIENCE":
      return `/explore/${r.id}`;
    case "GOAL":
      return `/grow/goals/${r.id}`;
    case "GROW_ENTRY":
      return "/grow/journal";
    case "IDEA":
      return "/inspire";
    case "CHALLENGE":
      return `/inspire/challenges/${r.id}`;
  }
}
