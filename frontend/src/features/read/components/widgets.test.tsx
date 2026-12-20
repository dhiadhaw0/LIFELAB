import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { useState } from "react";
import { describe, expect, it, vi } from "vitest";
import { move } from "./list-detail";
import { MonthlyBars } from "./reading-dashboard";
import { ProgressBar } from "./progress-bar";
import { RatingDisplay, StarRating } from "./star-rating";

describe("ProgressBar", () => {
  it("exposes its value to assistive technology", () => {
    render(<ProgressBar percent={42} label="Progress in Dune" />);
    const bar = screen.getByRole("progressbar", { name: "Progress in Dune" });
    expect(bar).toHaveAttribute("aria-valuenow", "42");
    expect(bar).toHaveAttribute("aria-valuemin", "0");
    expect(bar).toHaveAttribute("aria-valuemax", "100");
  });

  it("clamps out-of-range values and renders nothing without a percentage", () => {
    const { rerender } = render(<ProgressBar percent={250} label="p" />);
    expect(screen.getByRole("progressbar")).toHaveAttribute("aria-valuenow", "100");
    rerender(<ProgressBar percent={undefined} label="p" />);
    expect(screen.queryByRole("progressbar")).toBeNull();
  });
});

describe("StarRating", () => {
  function Harness({ onChange = vi.fn(), initial }: { onChange?: (v: number | undefined) => void; initial?: number }) {
    const [value, setValue] = useState<number | undefined>(initial);
    return (
      <StarRating
        value={value}
        onChange={(v) => {
          setValue(v);
          onChange(v);
        }}
      />
    );
  }

  it("is a radio group with one labelled option per star", () => {
    render(<Harness initial={3} />);
    expect(screen.getByRole("radiogroup", { name: "Your rating" })).toBeInTheDocument();
    expect(screen.getAllByRole("radio")).toHaveLength(5);
    expect(screen.getByRole("radio", { name: "3 stars" })).toBeChecked();
    expect(screen.getByRole("radio", { name: "1 star" })).not.toBeChecked();
  });

  it("sets a rating and takes it back by choosing the same star again", async () => {
    const onChange = vi.fn();
    render(<Harness onChange={onChange} />);
    await userEvent.click(screen.getByRole("radio", { name: "4 stars" }));
    expect(onChange).toHaveBeenLastCalledWith(4);
    await userEvent.click(screen.getByRole("radio", { name: "4 stars" }));
    expect(onChange).toHaveBeenLastCalledWith(undefined);
  });

  it("the read-only display is a single labelled image, and absent without a rating", () => {
    const { rerender } = render(<RatingDisplay value={4} />);
    expect(screen.getByRole("img", { name: "Rated 4 out of 5" })).toBeInTheDocument();
    rerender(<RatingDisplay value={undefined} />);
    expect(screen.queryByRole("img")).toBeNull();
  });
});

describe("MonthlyBars", () => {
  const months = [
    { month: "2026-01", count: 0 },
    { month: "2026-02", count: 2 },
    { month: "2026-03", count: 1 },
  ];

  it("summarises the chart in text for screen readers", () => {
    render(<MonthlyBars months={months} />);
    expect(screen.getByText(/3 books completed in the last 12 months/)).toBeInTheDocument();
    expect(screen.getByText(/Feb: 2, Mar: 1/)).toBeInTheDocument();
  });
});

describe("move", () => {
  it("swaps neighbours and leaves the ends alone", () => {
    expect(move(["a", "b", "c"], 1, -1)).toEqual(["b", "a", "c"]);
    expect(move(["a", "b", "c"], 1, 1)).toEqual(["a", "c", "b"]);
    expect(move(["a", "b", "c"], 0, -1)).toEqual(["a", "b", "c"]);
    expect(move(["a", "b", "c"], 2, 1)).toEqual(["a", "b", "c"]);
  });

  it("never mutates its input", () => {
    const ids = ["a", "b"];
    move(ids, 0, 1);
    expect(ids).toEqual(["a", "b"]);
  });
});
