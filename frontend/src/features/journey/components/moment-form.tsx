"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { FormAlert } from "@/components/common/form-alert";
import { TextField } from "@/components/common/text-field";
import { Button } from "@/components/ui/button";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { isApiError } from "@/lib/api/errors";
import { toMomentInput } from "../api";
import { localToday } from "../format";
import { useMomentMutations } from "../hooks";
import { momentSchema, type MomentFormValues } from "../schemas";
import type { Moment } from "../types";

function messageFor(error: unknown): string {
  if (isApiError(error)) {
    if (error.status === 409) return "This moment was changed somewhere else. Reload the page to see the latest version.";
    return error.message;
  }
  return "Something went wrong. Please try again.";
}

/** Write a moment of your own, or edit one. */
export function MomentForm({ moment, onDone }: { moment?: Moment; onDone: () => void }) {
  const { create, update } = useMomentMutations();
  const mutation = moment ? update : create;
  const idBase = moment ? `moment-${moment.id}` : "new-moment";
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<MomentFormValues>({
    resolver: zodResolver(momentSchema),
    defaultValues: { title: moment?.title ?? "", note: moment?.detail ?? "", date: moment?.date ?? localToday() },
  });

  return (
    <form
      noValidate
      className="space-y-4"
      onSubmit={handleSubmit((v) => {
        const fields = { title: v.title, note: v.note || undefined, date: v.date };
        if (moment) {
          update.mutate({ id: moment.id, input: toMomentInput(moment, fields) }, { onSuccess: onDone });
        } else {
          create.mutate(fields, {
            onSuccess: () => {
              reset({ title: "", note: "", date: localToday() });
              onDone();
            },
          });
        }
      })}
    >
      {mutation.isError && <FormAlert>{messageFor(mutation.error)}</FormAlert>}
      <div className="grid gap-4 sm:grid-cols-[1fr_12rem]">
        <TextField label="What happened" autoComplete="off" placeholder="Moved to a new city" error={errors.title?.message} {...register("title")} />
        <TextField label="Day" type="date" max={localToday()} error={errors.date?.message} {...register("date")} />
        <div className="space-y-1.5 sm:col-span-2">
          <Label htmlFor={`${idBase}-note`}>A few words about it (optional)</Label>
          <Textarea id={`${idBase}-note`} rows={3} maxLength={2000} aria-invalid={errors.note ? true : undefined} {...register("note")} />
          {errors.note && <p className="text-xs font-medium text-destructive">{errors.note.message}</p>}
        </div>
      </div>
      <div className="flex flex-wrap gap-2">
        <Button type="submit" disabled={mutation.isPending}>
          {mutation.isPending ? "Saving…" : moment ? "Save changes" : "Add to my timeline"}
        </Button>
        <Button type="button" variant="ghost" onClick={onDone}>
          Cancel
        </Button>
      </div>
    </form>
  );
}
