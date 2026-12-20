import { act, renderHook } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ApiError } from "@/lib/api/errors";
import { useAutosave } from "./use-autosave";

const equals = (a: string, b: string) => a === b;

function setup(initial = "a", save = vi.fn().mockResolvedValue(undefined)) {
  const hook = renderHook(({ value }) => useAutosave({ value, save, equals, delayMs: 1000 }), {
    initialProps: { value: initial },
  });
  return { ...hook, save };
}

beforeEach(() => vi.useFakeTimers());
afterEach(() => vi.useRealTimers());

describe("useAutosave", () => {
  it("does nothing until the value changes", async () => {
    const { result, save } = setup();
    await act(() => vi.advanceTimersByTimeAsync(5000));
    expect(save).not.toHaveBeenCalled();
    expect(result.current.state).toBe("saved");
  });

  it("debounces: a burst of edits becomes a single save of the latest value", async () => {
    const { result, rerender, save } = setup();
    rerender({ value: "ab" });
    await act(() => vi.advanceTimersByTimeAsync(600));
    rerender({ value: "abc" });
    await act(() => vi.advanceTimersByTimeAsync(600));
    expect(save).not.toHaveBeenCalled();
    expect(result.current.state).toBe("dirty");

    await act(() => vi.advanceTimersByTimeAsync(600));
    expect(save).toHaveBeenCalledTimes(1);
    expect(save).toHaveBeenCalledWith("abc");
    expect(result.current.state).toBe("saved");
  });

  it("never runs two saves at once and saves edits made while saving afterwards", async () => {
    let release!: () => void;
    const save = vi
      .fn()
      .mockImplementationOnce(() => new Promise<void>((r) => (release = r)))
      .mockResolvedValue(undefined);
    const { result, rerender } = setup("a", save);

    rerender({ value: "b" });
    await act(() => vi.advanceTimersByTimeAsync(1000));
    expect(save).toHaveBeenCalledTimes(1);
    expect(result.current.state).toBe("saving");

    rerender({ value: "c" }); // typed during the save
    await act(() => vi.advanceTimersByTimeAsync(1500));
    expect(save).toHaveBeenCalledTimes(1); // still waiting for the first one

    await act(async () => release());
    await act(() => vi.advanceTimersByTimeAsync(10));
    expect(save).toHaveBeenCalledTimes(2);
    expect(save).toHaveBeenLastCalledWith("c");
    expect(result.current.state).toBe("saved");
  });

  it("reports an error without retrying in a loop, then recovers on the next edit", async () => {
    const save = vi.fn().mockRejectedValueOnce(new Error("offline")).mockResolvedValue(undefined);
    const { result, rerender } = setup("a", save);
    rerender({ value: "b" });
    await act(() => vi.advanceTimersByTimeAsync(1000));
    expect(result.current.state).toBe("error");
    expect(result.current.error).toBe("offline");

    await act(() => vi.advanceTimersByTimeAsync(30_000));
    expect(save).toHaveBeenCalledTimes(1); // no retry storm

    rerender({ value: "bc" });
    await act(() => vi.advanceTimersByTimeAsync(1000));
    expect(save).toHaveBeenCalledTimes(2);
    expect(result.current.state).toBe("saved");
  });

  it("stops for good after a 409 conflict instead of overwriting someone else's work", async () => {
    const conflict = new ApiError({ status: 409, code: "CONFLICT", message: "changed elsewhere" });
    const save = vi.fn().mockRejectedValue(conflict);
    const { result, rerender } = setup("a", save);
    rerender({ value: "b" });
    await act(() => vi.advanceTimersByTimeAsync(1000));
    expect(result.current.state).toBe("conflict");

    rerender({ value: "bc" });
    await act(() => vi.advanceTimersByTimeAsync(5000));
    expect(save).toHaveBeenCalledTimes(1);
    expect(result.current.state).toBe("conflict");
  });

  it("flush saves immediately and reports whether everything is saved", async () => {
    const { result, rerender, save } = setup();
    rerender({ value: "b" });
    let ok = false;
    await act(async () => {
      ok = await result.current.flush();
    });
    expect(ok).toBe(true);
    expect(save).toHaveBeenCalledWith("b");

    const failing = vi.fn().mockRejectedValue(new Error("nope"));
    const second = setup("a", failing);
    second.rerender({ value: "x" });
    await act(async () => {
      ok = await second.result.current.flush();
    });
    expect(ok).toBe(false);
    expect(failing).toHaveBeenCalledTimes(1); // one attempt, not five
  });

  it("survives a save function that throws synchronously", async () => {
    const save = vi.fn().mockImplementationOnce(() => { throw new Error("sync boom"); }).mockResolvedValue(undefined);
    const { result, rerender } = setup("a", save);
    rerender({ value: "b" });
    await act(() => vi.advanceTimersByTimeAsync(1000));
    expect(result.current.state).toBe("error");
    rerender({ value: "bc" });
    await act(() => vi.advanceTimersByTimeAsync(1000));
    expect(result.current.state).toBe("saved");
  });
});
