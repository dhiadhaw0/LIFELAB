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
import { useChallengeMutations } from "../hooks";
import { challengeSchema, type ChallengeFormValues } from "../schemas";
import { AREAS, AREA_LABEL, type Challenge } from "../types";

/** A challenge of the person's own making: a name, a length of 3 to 60 days, and optionally why. */
export function CustomChallengeForm({ onStarted, onCancel }: { onStarted: (c: Challenge) => void; onCancel: () => void }) {
  const { start } = useChallengeMutations();
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<ChallengeFormValues>({
    resolver: zodResolver(challengeSchema),
    defaultValues: { title: "", description: "", area: "", totalDays: "7" },
  });

  return (
    <form
      noValidate
      className="space-y-4"
      onSubmit={handleSubmit((v) =>
        start.mutate(
          { title: v.title, description: v.description || undefined, area: v.area || undefined, totalDays: Number(v.totalDays) },
          { onSuccess: onStarted },
        ),
      )}
    >
      {start.isError && <FormAlert>{isApiError(start.error) ? start.error.message : "Could not start the challenge. Please try again."}</FormAlert>}
      <TextField label="Challenge" autoComplete="off" placeholder="One small thing, every day" error={errors.title?.message} {...register("title")} />
      <div className="grid gap-4 sm:grid-cols-2">
        <TextField label="Number of days" inputMode="numeric" hint="Between 3 and 60." error={errors.totalDays?.message} {...register("totalDays")} />
        <SelectField label="Where does it belong?" {...register("area")}>
          <option value="">Nowhere in particular</option>
          {AREAS.map((a) => (
            <option key={a} value={a}>
              {AREA_LABEL[a]}
            </option>
          ))}
        </SelectField>
      </div>
      <div className="space-y-1.5">
        <Label htmlFor="challenge-description">Why (optional)</Label>
        <Textarea id="challenge-description" rows={2} maxLength={2000} {...register("description")} />
        {errors.description && <p className="text-xs font-medium text-destructive">{errors.description.message}</p>}
      </div>
      <div className="flex flex-wrap gap-2">
        <Button type="submit" disabled={start.isPending}>
          {start.isPending ? "Starting…" : "Start the challenge"}
        </Button>
        <Button type="button" variant="ghost" onClick={onCancel}>
          Cancel
        </Button>
      </div>
    </form>
  );
}
