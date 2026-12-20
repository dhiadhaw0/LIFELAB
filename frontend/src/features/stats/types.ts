/** Mirrors com.lifelab.stats.dto.StatsResponse on the backend. */
export type StatsArea = "WRITE" | "READ" | "CREATE" | "EXPLORE" | "GROW" | "INSPIRE";

export type Stat = { key: string; label: string; value: number; unit?: string };

export type StatsResponse = { sections: { area: StatsArea; stats: Stat[] }[] };

export const AREA_LABEL: Record<StatsArea, string> = {
  WRITE: "Write",
  READ: "Read",
  CREATE: "Create",
  EXPLORE: "Explore",
  GROW: "Grow",
  INSPIRE: "Inspire",
};

export const AREA_HREF: Record<StatsArea, string> = {
  WRITE: "/write",
  READ: "/read",
  CREATE: "/create",
  EXPLORE: "/explore",
  GROW: "/grow",
  INSPIRE: "/inspire",
};
