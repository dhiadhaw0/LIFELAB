import { fireEvent, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { useState } from "react";
import { describe, expect, it } from "vitest";
import { MAX_TAGS, normalizeTag, TagInput } from "./tag-input";

function Harness({ initial = [] as string[] }) {
  const [tags, setTags] = useState(initial);
  return <TagInput tags={tags} onChange={setTags} suggestions={["fintech"]} />;
}

describe("normalizeTag", () => {
  it("trims, lower-cases and hyphenates like the server does", () => {
    expect(normalizeTag("  Fin  Tech ")).toBe("fin-tech");
  });
});

describe("TagInput", () => {
  it("adds a tag on Enter and on comma, normalised", async () => {
    render(<Harness />);
    const input = screen.getByLabelText("Tags");
    await userEvent.type(input, "Personal Growth{Enter}");
    await userEvent.type(input, "books,");
    expect(screen.getAllByRole("listitem").map((li) => li.textContent)).toEqual(["personal-growth", "books"]);
    expect(input).toHaveValue("");
  });

  it("removes tags with the button and with Backspace on an empty field", async () => {
    render(<Harness initial={["a", "b", "c"]} />);
    await userEvent.click(screen.getByRole("button", { name: "Remove tag b" }));
    expect(screen.queryByText("b")).not.toBeInTheDocument();
    await userEvent.type(screen.getByLabelText("Tags"), "{Backspace}");
    expect(screen.getAllByRole("listitem")).toHaveLength(1);
  });

  it("ignores duplicates and rejects invalid characters with a message", async () => {
    render(<Harness initial={["art"]} />);
    const input = screen.getByLabelText("Tags");
    await userEvent.type(input, "ART{Enter}");
    expect(screen.getAllByRole("listitem")).toHaveLength(1);

    await userEvent.type(input, "<script>{Enter}");
    expect(screen.getByText(/letters, numbers and hyphens/)).toBeInTheDocument();
    expect(screen.getAllByRole("listitem")).toHaveLength(1);
  });

  it("stops at the maximum number of tags", () => {
    render(<Harness initial={Array.from({ length: MAX_TAGS }, (_, i) => `t${i}`)} />);
    expect(screen.getByLabelText("Tags")).toBeDisabled();
    fireEvent.keyDown(screen.getByLabelText("Tags"), { key: "Enter" });
    expect(screen.getAllByRole("listitem")).toHaveLength(MAX_TAGS);
  });
});
