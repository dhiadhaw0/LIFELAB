"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { useForm, useWatch } from "react-hook-form";
import { FormAlert } from "@/components/common/form-alert";
import { TextField } from "@/components/common/text-field";
import { Button } from "@/components/ui/button";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import type { CurrentUser } from "@/features/auth/types";
import { isApiError } from "@/lib/api/errors";
import { useUpdateProfile } from "../hooks";
import { BIO_MAX, profileSchema, type ProfileValues } from "../schemas";

export function ProfileForm({ user }: { user: CurrentUser }) {
  const update = useUpdateProfile();
  const [saved, setSaved] = useState(false);
  const [serverError, setServerError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    setError,
    reset,
    control,
    formState: { errors, isDirty },
  } = useForm<ProfileValues>({
    resolver: zodResolver(profileSchema),
    defaultValues: { displayName: user.displayName, bio: user.bio ?? "" },
  });
  const bioLength = (useWatch({ control, name: "bio" }) ?? "").length;

  function onSubmit(values: ProfileValues) {
    setSaved(false);
    setServerError(null);
    update.mutate(values, {
      onSuccess: (fresh) => {
        reset({ displayName: fresh.displayName, bio: fresh.bio ?? "" });
        setSaved(true);
      },
      onError: (e) => {
        if (isApiError(e) && e.fieldErrors.length) {
          e.applyToForm((field, err) => setError(field as keyof ProfileValues, err));
        } else {
          setServerError(isApiError(e) ? e.message : "Could not save your profile.");
        }
      },
    });
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-5">
      {serverError && <FormAlert>{serverError}</FormAlert>}
      {saved && !isDirty && <FormAlert tone="success">Profile saved.</FormAlert>}
      <TextField label="Display name" autoComplete="name" error={errors.displayName?.message} {...register("displayName")} />
      <div className="space-y-1.5">
        <Label htmlFor="bio">Bio</Label>
        <Textarea
          id="bio"
          rows={4}
          aria-invalid={errors.bio ? true : undefined}
          aria-describedby="bio-count"
          placeholder="A few words about you"
          {...register("bio")}
        />
        <p id="bio-count" className={`text-xs ${errors.bio ? "font-medium text-destructive" : "text-muted-foreground"}`}>
          {errors.bio?.message ?? `${bioLength}/${BIO_MAX}`}
        </p>
      </div>
      <Button type="submit" disabled={update.isPending || !isDirty}>
        {update.isPending ? "Saving…" : "Save profile"}
      </Button>
    </form>
  );
}
