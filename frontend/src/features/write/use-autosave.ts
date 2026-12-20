"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { isApiError } from "@/lib/api/errors";

export type SaveState = "saved" | "dirty" | "saving" | "error" | "conflict";

type Options<T> = {
  /** The current editable value. Compared structurally with what was last saved. */
  value: T;
  /** Persist exactly this snapshot. Throw to signal failure; an ApiError with status 409 means a conflict. */
  save: (snapshot: T) => Promise<void>;
  equals: (a: T, b: T) => boolean;
  delayMs?: number;
};

/**
 * Debounced autosave with these guarantees:
 *  - at most one save in flight, so versions are always used in order;
 *  - edits made during a save are saved afterwards, never dropped;
 *  - after a failure nothing is retried in a loop: the next edit (or `flush`) tries again;
 *  - after a 409 conflict autosave stops, because retrying would only overwrite someone else's work.
 */
export function useAutosave<T>({ value, save, equals, delayMs = 2000 }: Options<T>) {
  const [state, setState] = useState<SaveState>("saved");
  const [error, setError] = useState<string | null>(null);

  const latest = useRef(value);
  const lastSaved = useRef(value);
  const inFlight = useRef<Promise<void> | null>(null);
  const timer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const stopped = useRef(false);
  const lastFailed = useRef(false);
  const saveRef = useRef(save);
  const equalsRef = useRef(equals);
  const runRef = useRef<() => Promise<void>>(async () => undefined);

  useEffect(() => {
    saveRef.current = save;
    equalsRef.current = equals;
  });

  const clearTimer = () => {
    if (timer.current) clearTimeout(timer.current);
    timer.current = null;
  };

  const run = useCallback(async (): Promise<void> => {
    if (inFlight.current) return inFlight.current;
    if (stopped.current || equalsRef.current(lastSaved.current, latest.current)) return;

    const snapshot = latest.current;
    setState("saving");
    // Deferred to a microtask so `inFlight` is assigned before anything (even a synchronous throw) can clear it.
    const task = Promise.resolve().then(async () => {
      try {
        await saveRef.current(snapshot);
        lastSaved.current = snapshot;
        lastFailed.current = false;
        setError(null);
      } catch (e) {
        lastFailed.current = true;
        if (isApiError(e) && e.status === 409) {
          stopped.current = true;
          setState("conflict");
        } else {
          setState("error");
        }
        setError(e instanceof Error ? e.message : "Could not save");
        return;
      } finally {
        inFlight.current = null;
      }
      if (equalsRef.current(lastSaved.current, latest.current)) {
        setState("saved");
      } else {
        setState("dirty");
        clearTimer();
        timer.current = setTimeout(() => void runRef.current(), 0); // edits arrived while saving: go again
      }
    });
    inFlight.current = task;
    return task;
  }, []);

  useEffect(() => {
    runRef.current = run;
  }, [run]);

  useEffect(() => {
    latest.current = value;
    if (stopped.current) return;
    if (equalsRef.current(lastSaved.current, value)) {
      if (!inFlight.current) setState("saved");
      return;
    }
    if (!inFlight.current) setState("dirty");
    clearTimer();
    timer.current = setTimeout(() => void run(), delayMs);
  }, [value, delayMs, run]);

  useEffect(() => clearTimer, []);

  /** Saves everything pending right now. Resolves true when nothing is left unsaved. */
  const flush = useCallback(async (): Promise<boolean> => {
    clearTimer();
    for (let i = 0; i < 5; i++) {
      if (inFlight.current) await inFlight.current;
      if (stopped.current) return false;
      if (equalsRef.current(lastSaved.current, latest.current)) return true;
      await run();
      if (lastFailed.current) return false; // do not hammer a failing server
    }
    return equalsRef.current(lastSaved.current, latest.current);
  }, [run]);

  /** Tell the hook the server now holds `snapshot` (e.g. after publish returned fresh data). */
  const markSaved = useCallback((snapshot: T) => {
    lastSaved.current = snapshot;
  }, []);

  return { state, error, flush, markSaved, hasUnsaved: state !== "saved" };
}
