"use client";

import { ArrowLeft, FileQuestion, Globe, GlobeLock, Heart, Pencil } from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { ConfirmButton } from "@/components/common/confirm-button";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { SelectField } from "@/components/common/select-field";
import { StarRating } from "@/components/common/star-rating";
import { Button, buttonVariants } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { isApiError } from "@/lib/api/errors";
import { cn } from "@/lib/utils";
import { toExperienceInput } from "../api";
import { useDeleteExperience, useExperience, useQuickChanges, useUpdateExperience } from "../hooks";
import { STATUS_LABEL, type Experience, type ExperienceStatus } from "../types";
import { ExperienceCover } from "./experience-cover";
import { ExperienceForm } from "./experience-form";
import { ExperienceFacts } from "./experience-view";
import { PhotosPanel } from "./photos-panel";

function messageFor(error: unknown): string {
  if (isApiError(error)) {
    if (error.status === 409) return "This experience was changed somewhere else. Reload the page to see the latest version.";
    return error.message;
  }
  return "Something went wrong. Please try again.";
}

function RatingPanel({ experience }: { experience: Experience }) {
  const update = useUpdateExperience(experience.id);
  return (
    <div className="space-y-2">
      <p className="text-sm leading-none font-medium">Your rating</p>
      <StarRating
        value={experience.rating}
        disabled={update.isPending}
        onChange={(rating) => update.mutate(toExperienceInput(experience, { rating }))}
      />
      {update.isError && <FormAlert>{messageFor(update.error)}</FormAlert>}
    </div>
  );
}

function SharingPanel({ experience }: { experience: Experience }) {
  const { setVisibility } = useQuickChanges(experience.id);
  const [confirming, setConfirming] = useState(false);
  const isPublic = experience.visibility === "PUBLIC";

  return (
    <section aria-label="Sharing" className="space-y-3 rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
      <h2 className="font-heading text-2xl font-semibold">Sharing</h2>
      {isPublic ? (
        <>
          <p className="text-sm text-muted-foreground">
            This experience and its photos are public. Anyone with the link can read it; your email is never shown.
          </p>
          <div className="flex flex-wrap items-center gap-2">
            <Link href={`/x/${experience.id}`} className={cn(buttonVariants({ variant: "secondary" }), "h-9 px-4")}>
              <Globe aria-hidden /> View public page
            </Link>
            <Button type="button" variant="ghost" disabled={setVisibility.isPending} onClick={() => setVisibility.mutate("PRIVATE")}>
              <GlobeLock aria-hidden /> Make private
            </Button>
          </div>
        </>
      ) : confirming ? (
        <div className="space-y-3" role="group" aria-label="Confirm sharing">
          <p className="text-sm">Anyone with the link will be able to see this experience and all of its photos. Share it?</p>
          <div className="flex gap-2">
            <Button
              type="button"
              disabled={setVisibility.isPending}
              onClick={() => setVisibility.mutate("PUBLIC", { onSuccess: () => setConfirming(false) })}
            >
              Yes, make it public
            </Button>
            <Button type="button" variant="ghost" onClick={() => setConfirming(false)}>
              Cancel
            </Button>
          </div>
        </div>
      ) : (
        <>
          <p className="text-sm text-muted-foreground">Only you can see this experience. You can share it with anyone through a public link.</p>
          <Button type="button" variant="secondary" onClick={() => setConfirming(true)}>
            <Globe aria-hidden /> Make public
          </Button>
        </>
      )}
      {setVisibility.isError && <FormAlert>{messageFor(setVisibility.error)}</FormAlert>}
    </section>
  );
}

function ExperienceHeader({ experience, onEdit }: { experience: Experience; onEdit: () => void }) {
  const router = useRouter();
  const { setFavorite } = useQuickChanges(experience.id);
  const remove = useDeleteExperience();

  return (
    <header className="grid gap-6 md:grid-cols-[minmax(0,18rem)_1fr]">
      <ExperienceCover url={experience.coverUrl} title={experience.title} />
      <div className="space-y-3">
        <ExperienceFacts
          experience={experience}
          actions={
            <div className="flex flex-wrap gap-2 pt-2">
              <Button
                type="button"
                variant="secondary"
                aria-pressed={experience.favorite}
                disabled={setFavorite.isPending}
                onClick={() => setFavorite.mutate(!experience.favorite)}
              >
                <Heart className={experience.favorite ? "fill-terracotta text-terracotta" : ""} aria-hidden />
                {experience.favorite ? "Favourite" : "Add to favourites"}
              </Button>
              <Button type="button" variant="secondary" onClick={onEdit}>
                <Pencil aria-hidden /> Edit details
              </Button>
              <ConfirmButton
                label="Delete experience"
                confirmLabel="Yes, delete this experience"
                disabled={remove.isPending}
                onConfirm={() => remove.mutate(experience.id, { onSuccess: () => router.push("/explore") })}
              />
            </div>
          }
        />
        {setFavorite.isError && <FormAlert>{messageFor(setFavorite.error)}</FormAlert>}
        {remove.isError && <FormAlert>{messageFor(remove.error)}</FormAlert>}
      </div>
    </header>
  );
}

function ExperienceView({ experience }: { experience: Experience }) {
  const [editing, setEditing] = useState(false);
  const { setStatus } = useQuickChanges(experience.id);

  if (editing) {
    return (
      <div className="mx-auto max-w-2xl">
        <h1 className="mb-6 font-heading text-3xl font-semibold">Edit experience</h1>
        <ExperienceForm experience={experience} onSaved={() => setEditing(false)} onCancel={() => setEditing(false)} />
      </div>
    );
  }

  return (
    <div className="space-y-10">
      <Link href="/explore" className="inline-flex items-center gap-1 text-sm text-muted-foreground hover:text-foreground">
        <ArrowLeft className="size-4" aria-hidden /> Journal
      </Link>

      <ExperienceHeader experience={experience} onEdit={() => setEditing(true)} />

      <section aria-label="Where it stands" className="space-y-4 rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
        <h2 className="font-heading text-2xl font-semibold">Where it stands</h2>
        <div className="grid gap-5 sm:grid-cols-2">
          <div className="space-y-2">
            <SelectField
              label="Status"
              value={experience.status}
              disabled={setStatus.isPending}
              onChange={(e) => setStatus.mutate(e.target.value as ExperienceStatus)}
            >
              {(Object.keys(STATUS_LABEL) as ExperienceStatus[]).map((s) => (
                <option key={s} value={s}>
                  {STATUS_LABEL[s]}
                </option>
              ))}
            </SelectField>
            <p className="text-xs text-muted-foreground">Marking it as visited dates it today unless you already gave a date.</p>
            {setStatus.isError && <FormAlert>{messageFor(setStatus.error)}</FormAlert>}
          </div>
          {experience.status === "DONE" ? (
            <RatingPanel experience={experience} />
          ) : (
            <p className="self-end text-sm text-muted-foreground">You can rate it once you have been.</p>
          )}
        </div>
      </section>

      <PhotosPanel experience={experience} />
      <SharingPanel experience={experience} />
    </div>
  );
}

export function ExperienceDetail({ id }: { id: string }) {
  const { data: experience, error, isPending, refetch } = useExperience(id);

  if (isPending) {
    return (
      <div className="space-y-5" aria-busy="true" aria-label="Loading experience">
        <Skeleton className="h-10 w-2/3" />
        <Skeleton className="h-48 w-full rounded-3xl" />
      </div>
    );
  }

  if (error || !experience) {
    const notFound = isApiError(error) && error.status === 404;
    return (
      <div className="mx-auto max-w-lg py-16">
        <EmptyState
          icon={<FileQuestion />}
          title={notFound ? "We cannot find that experience" : "Something went wrong"}
          description={notFound ? "It may have been deleted, or it belongs to someone else." : "Check your connection and try again."}
          action={
            notFound ? (
              <Link href="/explore" className={cn(buttonVariants({ variant: "secondary" }), "mt-1")}>
                Back to your journal
              </Link>
            ) : (
              <button className={cn(buttonVariants({ variant: "secondary" }), "mt-1")} onClick={() => refetch()}>
                Try again
              </button>
            )
          }
        />
      </div>
    );
  }

  // Keyed by id so opening another experience always starts from that experience's state.
  return <ExperienceView key={experience.id} experience={experience} />;
}
