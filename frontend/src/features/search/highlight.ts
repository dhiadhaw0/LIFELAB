export type Piece = { text: string; match: boolean };

/**
 * Splits text into pieces so the words searched for can be marked. It returns data, never HTML: the caller renders each
 * piece as text, so nothing a person wrote can ever become markup.
 */
export function highlight(text: string, query: string): Piece[] {
  const words = [...new Set(query.toLowerCase().split(/\s+/).filter(Boolean))].sort((a, b) => b.length - a.length);
  if (words.length === 0 || !text) return [{ text, match: false }];
  const pattern = new RegExp(`(${words.map((w) => w.replace(/[.*+?^${}()|[\]\\]/g, "\\$&")).join("|")})`, "gi");
  return text
    .split(pattern)
    .filter((t) => t !== "")
    .map((t) => ({ text: t, match: words.includes(t.toLowerCase()) }));
}
