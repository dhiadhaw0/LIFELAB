import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { Markdown } from "./markdown";

describe("Markdown", () => {
  it("renders formatting", () => {
    render(<Markdown>{"Some **bold** and _italic_ text\n\n- one\n- two"}</Markdown>);
    expect(screen.getByText("bold").tagName).toBe("STRONG");
    expect(screen.getByText("italic").tagName).toBe("EM");
    expect(screen.getAllByRole("listitem")).toHaveLength(2);
  });

  it("shifts headings down so the page keeps a single h1", () => {
    render(<Markdown>{"# Big\n\n## Medium"}</Markdown>);
    expect(screen.queryByRole("heading", { level: 1 })).not.toBeInTheDocument();
    expect(screen.getByRole("heading", { level: 2, name: "Big" })).toBeInTheDocument();
    expect(screen.getByRole("heading", { level: 3, name: "Medium" })).toBeInTheDocument();
  });

  it("lets each block follow the direction of its own language, so Arabic reads right to left", () => {
    render(<Markdown>{"مرحبا بكم في المقال\n\n## عنوان فرعي\n\n- نقطة أولى"}</Markdown>);
    expect(screen.getByText("مرحبا بكم في المقال")).toHaveAttribute("dir", "auto");
    expect(screen.getByRole("heading", { level: 3, name: "عنوان فرعي" })).toHaveAttribute("dir", "auto");
    expect(screen.getByRole("list")).toHaveAttribute("dir", "auto");
  });

  it("never turns raw HTML into elements", () => {
    const { container } = render(
      <Markdown>{'<script>alert(1)</script>\n\n<img src=x onerror="alert(1)">\n\n<iframe src="https://evil.example"></iframe>\n\n<b onclick="x()">hi</b>'}</Markdown>,
    );
    expect(container.querySelector("script, iframe, img, b")).toBeNull();
    expect(container.querySelector("[onerror], [onclick]")).toBeNull();
    // it is shown as inert text instead
    expect(container.textContent).toContain("<script>alert(1)</script>");
  });

  it("does not render images, which could track readers", () => {
    const { container } = render(<Markdown>{"![tracker](https://evil.example/pixel.gif)"}</Markdown>);
    expect(container.querySelector("img")).toBeNull();
  });

  it("drops javascript: links but keeps safe ones, opened safely in a new tab", () => {
    render(<Markdown>{"[bad](javascript:alert(1)) and [good](https://example.com/a)"}</Markdown>);
    const bad = screen.getByText("bad");
    expect(bad.getAttribute("href") ?? "").not.toMatch(/javascript:/i);
    const good = screen.getByRole("link", { name: "good" });
    expect(good).toHaveAttribute("href", "https://example.com/a");
    expect(good).toHaveAttribute("target", "_blank");
    expect(good.getAttribute("rel")).toContain("noopener");
    expect(good.getAttribute("rel")).toContain("noreferrer");
    expect(good.getAttribute("rel")).toContain("ugc");
  });

  it("supports GitHub-style tables and strikethrough", () => {
    render(<Markdown>{"| a | b |\n|---|---|\n| 1 | 2 |\n\n~~gone~~"}</Markdown>);
    expect(screen.getByRole("table")).toBeInTheDocument();
    expect(screen.getByText("gone").tagName).toBe("DEL");
  });
});
