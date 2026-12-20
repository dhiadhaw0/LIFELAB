import { describe, expect, it } from "vitest";
import { dateRange, formatCoordinates, mapUrl, whenLabel } from "./format";

describe("dateRange", () => {
  it("is empty without a start, a single day when the end is missing or equal, a range otherwise", () => {
    expect(dateRange(undefined, "2026-03-05")).toBeUndefined();
    expect(dateRange("2026-03-01", undefined)).toBe("Mar 1, 2026");
    expect(dateRange("2026-03-01", "2026-03-01")).toBe("Mar 1, 2026");
    expect(dateRange("2026-03-01", "2026-03-08")).toBe("Mar 1, 2026 to Mar 8, 2026");
  });
});

describe("whenLabel", () => {
  it("words the date by status", () => {
    expect(whenLabel("DONE", "2026-03-01", undefined)).toBe("Visited Mar 1, 2026");
    expect(whenLabel("PLANNED", "2026-09-01", "2026-09-05")).toBe("Planned for Sep 1, 2026 to Sep 5, 2026");
    expect(whenLabel("WISHLIST", "2027-01-01", undefined)).toBe("Hoping for Jan 1, 2027");
    expect(whenLabel("WISHLIST", undefined, undefined)).toBeUndefined();
  });
});

describe("formatCoordinates", () => {
  it("shows hemispheres instead of signs", () => {
    expect(formatCoordinates(48.8566, 2.3522)).toBe("48.8566° N, 2.3522° E");
    expect(formatCoordinates(-33.8688, -70.5)).toBe("33.8688° S, 70.5000° W");
  });
});

describe("mapUrl", () => {
  it("links to OpenStreetMap by coordinates when it has them", () => {
    expect(mapUrl({ latitude: 38.7223, longitude: -9.1393, location: "Lisbon" })).toBe(
      "https://www.openstreetmap.org/?mlat=38.7223&mlon=-9.1393#map=13/38.7223/-9.1393",
    );
  });

  it("falls back to a search by place name, encoded", () => {
    expect(mapUrl({ location: " Sainte-Foy & co " })).toBe("https://www.openstreetmap.org/search?query=Sainte-Foy%20%26%20co");
  });

  it("has nothing to link to without coordinates or a place", () => {
    expect(mapUrl({})).toBeUndefined();
    expect(mapUrl({ location: "   " })).toBeUndefined();
    expect(mapUrl({ latitude: 1 })).toBeUndefined();
  });
});
