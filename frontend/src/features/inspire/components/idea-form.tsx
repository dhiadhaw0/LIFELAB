"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { FormAlert } from "@/components/common/form-alert";
import { SelectField } from "@/components/common/select-field";
import { TextField } from "@/components/common/text-field";
import { Button } from "@/components/ui/button";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { isApiError } from "@/lib/api/errors";
import { toIdeaInput } from "../api";
import { useIdeaMutations } from "../hooks";
import { ideaSchema, type IdeaFormValues } from "../schemas";
import { AREAS, AREA_LABEL, type Idea } from "../types";

function messageFor(error: unknown): string {
  if (isApiError(error)) {
    if (error.status === 409) return "This idea was changed somewhere else. Reload the page to see the latest version, then try again.";
    return error.message;
  }
  return "Could not save the idea. Please try again.";
}

/** Create or edit an idea. */
export function IdeaForm({ idea, onSaved, onCancel }: { idea?: Idea; onSaved: (idea: Idea) => void; onCancel?: () => void }) {
  const { create, update } = useIdeaMutations();
  const mutation = idea ? update : create;
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<IdeaFormValues>({
    resolver: zodResolver(ideaSchema),
    defaultValues: { title: idea?.title ?? "", note: idea?.note ?? "", area: idea?.area ?? "" },
  });

  function onSubmit(v: IdeaFormValues) {
    const fields = { title: v.title, note: v.note || undefined, area: v.area || undefined };
    if (idea) {
      update.mutate({ id: idea.id, input: toIdeaInput(idea, fields) }, { onSuccess: onSaved });
    } else {
      create.mutate(fields, { onSuccess: onSaved });
    }
  }

  const prefix = idea ? `idea-${idea.id}` : "idea-new";
  return (
    <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-4">
      {mutation.isError && <FormAlert>{messageFor(mutation.error)}</FormAlert>}
      <TextField label="Idea" autoComplete="off" placeholder="What would you like to try?" error={errors.title?.message} {...register("title")} />
      <div className="space-y-1.5">
        <Label htmlFor={`${prefix}-note`}>Notes (optional)</Label>
        <Textarea id={`${prefix}-note`} rows={3} maxLength={5000} aria-invalid={errors.note ? true : undefined} {...register("note")} />
        {errors.note && <p className="text-xs font-medium text-destructive">{errors.note.message}</p>}
      </div>
      <SelectField label="Where does it belong?" {...register("area")}>
        <option value="">Nowhere in particular</option>
        {AREAS.map((a) => (
          <option key={a} value={a}>
            {AREA_LABEL[a]}
          </option>
        ))}
      </SelectField>
      <div className="flex flex-wrap gap-2">
        <Button type="submit" disabled={mutation.isPending}>
          {mutation.isPending ? "Saving…" : idea ? "Save changes" : "Keep this idea"}
        </Button>
        {onCancel && (
          <Button type="button" variant="ghost" onClick={onCancel}>
            Cancel
          </Button>
        )}
      </div>
    </form>
  );
}
