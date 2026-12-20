"use client";

import { useState } from "react";
import { FormAlert } from "@/components/common/form-alert";
import { Button } from "@/components/ui/button";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { isApiError } from "@/lib/api/errors";
import { toProjectInput } from "../api";
import { useUpdateProject } from "../hooks";
import { TEXT_MAX } from "../schemas";
import type { Project } from "../types";

/** Personal notes and the final result. Each is saved on its own; the rest of the project is sent back unchanged. */
export function NotesResultPanel({ project }: { project: Project }) {
  const update = useUpdateProject(project.id);
  const [notes, setNotes] = useState(project.notes ?? "");
  const [result, setResult] = useState(project.finalResult ?? "");
  const notesDirty = notes.trim() !== (project.notes ?? "");
  const resultDirty = result.trim() !== (project.finalResult ?? "");

  return (
    <section aria-label="Notes and final result" className="space-y-6">
      {update.isError && (
        <FormAlert>
          {isApiError(update.error) && update.error.status === 409
            ? "This project was changed somewhere else. Reload the page to see the latest version."
            : "Could not save. Please try again."}
        </FormAlert>
      )}

      <form
        className="space-y-2"
        onSubmit={(e) => {
          e.preventDefault();
          update.mutate(toProjectInput(project, { notes: notes.trim() || undefined }));
        }}
      >
        <h2 className="font-heading text-2xl font-semibold">
          <Label htmlFor="project-notes" className="text-2xl font-semibold">
            Personal notes
          </Label>
        </h2>
        <Textarea
          id="project-notes"
          rows={5}
          value={notes}
          maxLength={TEXT_MAX}
          placeholder="Ideas, mistakes, things to remember next time"
          onChange={(e) => setNotes(e.target.value)}
        />
        <Button type="submit" variant="secondary" disabled={!notesDirty || update.isPending}>
          Save notes
        </Button>
      </form>

      <form
        className="space-y-2"
        onSubmit={(e) => {
          e.preventDefault();
          update.mutate(toProjectInput(project, { finalResult: result.trim() || undefined }));
        }}
      >
        <h2 className="font-heading text-2xl font-semibold">
          <Label htmlFor="project-result" className="text-2xl font-semibold">
            Final result
          </Label>
        </h2>
        <Textarea
          id="project-result"
          rows={5}
          value={result}
          maxLength={TEXT_MAX}
          placeholder="How did it turn out? What would you do differently?"
          onChange={(e) => setResult(e.target.value)}
        />
        <Button type="submit" variant="secondary" disabled={!resultDirty || update.isPending}>
          Save final result
        </Button>
      </form>
    </section>
  );
}
