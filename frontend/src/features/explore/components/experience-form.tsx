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
import { toExperienceInput } from "../api";
import { useCreateExperience, useExperienceCategories, useUpdateExperience } from "../hooks";
import { blankToUndefined, coordinateOrUndefined, experienceSchema, TEXT_MAX, TIPS_MAX, type ExperienceFormValues } from "../schemas";
import {
  CATEGORY_SUGGESTIONS,
  KIND_LABEL,
  STATUS_LABEL,
  type Experience,
  type ExperienceInput,
  type ExperienceKind,
  type ExperienceStatus,
} from "../types";

const STATUSES: ExperienceStatus[] = ["WISHLIST", "PLANNED", "DONE"];

function messageFor(error: unknown): string {
  if (isApiError(error)) {
    if (error.status === 409) return "This experience was changed somewhere else. Reload the page to see the latest version, then try again.";
    return error.message;
  }
  return "Could not save the experience. Please try again.";
}

/**
 * Create or edit an experience. Editing keeps the rating, favourite and visibility (they have their own controls on the
 * page) by building the full PUT body from the experience as the server last returned it.
 */
export function ExperienceForm({
  experience,
  onSaved,
  onCancel,
}: {
  experience?: Experience;
  onSaved: (experience: Experience) => void;
  onCancel?: () => void;
}) {
  const categories = useExperienceCategories();
  const create = useCreateExperience();
  const update = useUpdateExperience(experience?.id ?? "");
  const mutation = experience ? update : create;

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<ExperienceFormValues>({
    resolver: zodResolver(experienceSchema),
    defaultValues: {
      title: experience?.title ?? "",
      kind: experience?.kind ?? "PLACE",
      status: experience?.status ?? "WISHLIST",
      description: experience?.description ?? "",
      tips: experience?.tips ?? "",
      location: experience?.location ?? "",
      category: experience?.category ?? "",
      latitude: experience?.latitude !== undefined ? String(experience.latitude) : "",
      longitude: experience?.longitude !== undefined ? String(experience.longitude) : "",
      startDate: experience?.startDate ?? "",
      endDate: experience?.endDate ?? "",
    },
  });

  const suggestions = [...new Set([...(categories.data?.map((c) => c.category) ?? []), ...CATEGORY_SUGGESTIONS])];

  function onSubmit(v: ExperienceFormValues) {
    const fields: Partial<ExperienceInput> = {
      title: v.title,
      kind: v.kind,
      status: v.status,
      description: blankToUndefined(v.description),
      tips: blankToUndefined(v.tips),
      location: blankToUndefined(v.location),
      category: blankToUndefined(v.category),
      latitude: coordinateOrUndefined(v.latitude),
      longitude: coordinateOrUndefined(v.longitude),
      startDate: blankToUndefined(v.startDate),
      endDate: blankToUndefined(v.endDate),
    };
    const input: ExperienceInput = experience ? toExperienceInput(experience, fields) : { title: v.title, ...fields };
    mutation.mutate(input, { onSuccess: onSaved });
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-6">
      {mutation.isError && <FormAlert>{messageFor(mutation.error)}</FormAlert>}

      <div className="grid gap-5 sm:grid-cols-2">
        <div className="sm:col-span-2">
          <TextField label="Title" autoComplete="off" error={errors.title?.message} {...register("title")} />
        </div>
        <SelectField label="Type" {...register("kind")}>
          {(Object.keys(KIND_LABEL) as ExperienceKind[]).map((k) => (
            <option key={k} value={k}>
              {KIND_LABEL[k]}
            </option>
          ))}
        </SelectField>
        <SelectField label="Status" {...register("status")}>
          {STATUSES.map((s) => (
            <option key={s} value={s}>
              {STATUS_LABEL[s]}
            </option>
          ))}
        </SelectField>
        <TextField label="Location" autoComplete="off" hint="A city, a region, an address." error={errors.location?.message} {...register("location")} />
        <div>
          <TextField
            label="Category"
            autoComplete="off"
            list="experience-categories"
            hint="Pick a suggestion or type your own."
            error={errors.category?.message}
            {...register("category")}
          />
          <datalist id="experience-categories">
            {suggestions.map((c) => (
              <option key={c} value={c} />
            ))}
          </datalist>
        </div>
        <TextField label="Start date" type="date" error={errors.startDate?.message} {...register("startDate")} />
        <TextField label="End date" type="date" error={errors.endDate?.message} {...register("endDate")} />
        <TextField
          label="Latitude"
          inputMode="decimal"
          autoComplete="off"
          hint="Optional, for the map link."
          error={errors.latitude?.message}
          {...register("latitude")}
        />
        <TextField label="Longitude" inputMode="decimal" autoComplete="off" error={errors.longitude?.message} {...register("longitude")} />
        <div className="space-y-1.5 sm:col-span-2">
          <Label htmlFor="experience-description">Story or description</Label>
          <Textarea
            id="experience-description"
            rows={5}
            maxLength={TEXT_MAX}
            placeholder="What was it like, or what do you hope it will be?"
            aria-invalid={errors.description ? true : undefined}
            {...register("description")}
          />
          {errors.description && <p className="text-xs font-medium text-destructive">{errors.description.message}</p>}
        </div>
        <div className="space-y-1.5 sm:col-span-2">
          <Label htmlFor="experience-tips">Tips and recommendations</Label>
          <Textarea
            id="experience-tips"
            rows={3}
            maxLength={TIPS_MAX}
            placeholder="What would you tell a friend going there?"
            aria-invalid={errors.tips ? true : undefined}
            {...register("tips")}
          />
          {errors.tips && <p className="text-xs font-medium text-destructive">{errors.tips.message}</p>}
        </div>
      </div>

      <p className="text-xs text-muted-foreground">New experiences are private. You can add photos after saving, and choose to share it later.</p>

      <div className="flex flex-wrap gap-2">
        <Button type="submit" disabled={mutation.isPending}>
          {mutation.isPending ? "Saving…" : experience ? "Save changes" : "Save experience"}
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
