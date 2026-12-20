export type FormatAction = "bold" | "italic" | "code" | "link" | "heading" | "quote" | "bullet" | "numbered";

export type FormatResult = { text: string; selectionStart: number; selectionEnd: number };

const WRAP: Partial<Record<FormatAction, [string, string, string]>> = {
  bold: ["**", "**", "bold text"],
  italic: ["_", "_", "italic text"],
  code: ["`", "`", "code"],
};

const LINE_PREFIX: Partial<Record<FormatAction, string>> = {
  heading: "## ",
  quote: "> ",
  bullet: "- ",
};

/**
 * Applies a Markdown formatting action to the selected range of `text`. Pure so it can be tested
 * without a DOM: the editor just feeds it the textarea's value and selection.
 */
export function applyFormat(text: string, start: number, end: number, action: FormatAction): FormatResult {
  const wrap = WRAP[action];
  if (wrap) {
    const [open, close, placeholder] = wrap;
    const selected = text.slice(start, end);
    // Toggle off when the selection is already wrapped.
    if (selected.length > 0 && text.slice(start - open.length, start) === open && text.slice(end, end + close.length) === close) {
      return {
        text: text.slice(0, start - open.length) + selected + text.slice(end + close.length),
        selectionStart: start - open.length,
        selectionEnd: end - open.length,
      };
    }
    const inner = selected || placeholder;
    return {
      text: text.slice(0, start) + open + inner + close + text.slice(end),
      selectionStart: start + open.length,
      selectionEnd: start + open.length + inner.length,
    };
  }

  if (action === "link") {
    const label = text.slice(start, end) || "link text";
    const url = "https://";
    const out = text.slice(0, start) + `[${label}](${url})` + text.slice(end);
    const urlStart = start + label.length + 3; // after "[label]("
    return { text: out, selectionStart: urlStart, selectionEnd: urlStart + url.length };
  }

  if (action === "numbered") return prefixLines(text, start, end, (i) => `${i + 1}. `, /^\d+\.\s/);
  const prefix = LINE_PREFIX[action]!;
  return prefixLines(text, start, end, () => prefix, new RegExp(`^${prefix.replace(/[-*+>#]/g, "\\$&")}`));
}

/** Adds (or, when every line already has it, removes) a prefix on each line touched by the selection. */
function prefixLines(
  text: string,
  start: number,
  end: number,
  prefixFor: (index: number) => string,
  existing: RegExp,
): FormatResult {
  const lineStart = text.lastIndexOf("\n", start - 1) + 1;
  const nl = text.indexOf("\n", end);
  const lineEnd = nl === -1 ? text.length : nl;
  const lines = text.slice(lineStart, lineEnd).split("\n");
  const allPrefixed = lines.every((l) => existing.test(l));
  const next = lines.map((l, i) => (allPrefixed ? l.replace(existing, "") : prefixFor(i) + l.replace(existing, "")));
  const block = next.join("\n");
  return {
    text: text.slice(0, lineStart) + block + text.slice(lineEnd),
    selectionStart: lineStart,
    selectionEnd: lineStart + block.length,
  };
}
