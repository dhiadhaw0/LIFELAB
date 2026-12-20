import { formatDay } from "@/lib/format";
import type { ExperienceStatus } from "./types";

export { formatDay, monthLabel, plural } from "@/lib/format";

/**
 * "12 Mar 2026", "12 Mar 2026 to 20 Mar 2026", or nothing. The wording follows the status:
 * a wishlist or planned experience is "expected", a visited one is dated plainly.
 */
export function dateRange(start: string | undefined, end: string | undefined): string | undefined {
  if (!start) return undefined;
  if (!end || end === start) return formatDay(start);
  return `${formatDay(start)} to ${formatDay(end)}`;
}

/** "Planned for 12 Mar 2026", "Visited 12 Mar 2026", "On the wishlist". */
export function whenLabel(status: ExperienceStatus, start: string | undefined, end: string | undefined): string | undefined {
  const range = dateRange(start, end);
  if (status === "DONE") return range ? `Visited ${range}` : undefined;
  if (status === "PLANNED") return range ? `Planned for ${range}` : undefined;
  return range ? `Hoping for ${range}` : undefined;
}

/** "48.8566° N, 2.3522° E". */
export function formatCoordinates(lat: number, lon: number): string {
  const part = (v: number, pos: string, neg: string) => `${Math.abs(v).toFixed(4)}° ${v >= 0 ? pos : neg}`;
  return `${part(lat, "N", "S")}, ${part(lon, "E", "W")}`;
}

/**
 * A plain link to OpenStreetMap, the optional map for an experience: nothing is loaded from it until the reader
 * clicks. Coordinates win over the place name; without either there is nothing to link to.
 */
export function mapUrl(e: { latitude?: number; longitude?: number; location?: string }): string | undefined {
  if (e.latitude !== undefined && e.longitude !== undefined) {
    return `https://www.openstreetmap.org/?mlat=${e.latitude}&mlon=${e.longitude}#map=13/${e.latitude}/${e.longitude}`;
  }
  const place = e.location?.trim();
  return place ? `https://www.openstreetmap.org/search?query=${encodeURIComponent(place)}` : undefined;
}
