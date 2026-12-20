"use client";

import { ImagePlus, Images, Pencil } from "lucide-react";
import { useRef, useState } from "react";
import { ConfirmButton } from "@/components/common/confirm-button";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { isApiError } from "@/lib/api/errors";
import { validateImageFile } from "@/lib/image-file";
import { useExperiencePhotos } from "../hooks";
import type { Experience, ExperienceImage } from "../types";

const PHOTO_MAX_BYTES = 10 * 1024 * 1024;

/** The cover is the flagged photo, or the first one while none is flagged: the server's coverUrl is the source of truth. */
const isCover = (experience: Experience, photo: ExperienceImage) => photo.cover || photo.url === experience.coverUrl;

function PhotoEditor({ experience, photo, onDone }: { experience: Experience; photo: ExperienceImage; onDone: () => void }) {
  const { updateImage } = useExperiencePhotos(experience.id);
  const [caption, setCaption] = useState(photo.caption ?? "");
  const [cover, setCover] = useState(isCover(experience, photo));
  const id = `photo-${photo.id}`;

  return (
    <form
      className="space-y-3"
      onSubmit={(e) => {
        e.preventDefault();
        updateImage.mutate({ imageId: photo.id, input: { caption: caption.trim() || undefined, cover } }, { onSuccess: onDone });
      }}
    >
      {updateImage.isError && <FormAlert>{isApiError(updateImage.error) ? updateImage.error.message : "Could not save."}</FormAlert>}
      <div className="space-y-1.5">
        <Label htmlFor={`${id}-caption`}>Caption</Label>
        <Input id={`${id}-caption`} value={caption} maxLength={200} onChange={(e) => setCaption(e.target.value)} className="h-10" />
      </div>
      <label className="flex items-center gap-2 text-sm">
        <input type="checkbox" checked={cover} onChange={(e) => setCover(e.target.checked)} className="size-4 accent-terracotta" />
        Use as the cover photo
      </label>
      <div className="flex gap-2">
        <Button type="submit" size="sm" disabled={updateImage.isPending}>
          Save photo
        </Button>
        <Button type="button" size="sm" variant="ghost" onClick={onDone}>
          Cancel
        </Button>
      </div>
    </form>
  );
}

/** The experience's photo gallery. The first photo is the cover unless another one is chosen. */
export function PhotosPanel({ experience }: { experience: Experience }) {
  const { addImage, deleteImage } = useExperiencePhotos(experience.id);
  const input = useRef<HTMLInputElement>(null);
  const [editing, setEditing] = useState<string | null>(null);
  const [problem, setProblem] = useState<string | null>(null);

  function pick(files: FileList | null) {
    const file = files?.[0];
    if (!file) return;
    const message = validateImageFile(file, PHOTO_MAX_BYTES);
    setProblem(message);
    if (!message) addImage.mutate({ file });
  }

  return (
    <section aria-label="Photos" className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 className="font-heading text-2xl font-semibold">Photos</h2>
        <Button type="button" variant="secondary" disabled={addImage.isPending} onClick={() => input.current?.click()}>
          <ImagePlus aria-hidden /> {addImage.isPending ? "Uploading…" : "Add a photo"}
        </Button>
        <input
          ref={input}
          type="file"
          accept="image/jpeg,image/png"
          className="sr-only"
          aria-label="Photo file"
          tabIndex={-1}
          onChange={(e) => {
            pick(e.target.files);
            e.target.value = "";
          }}
        />
      </div>
      {problem && <FormAlert>{problem}</FormAlert>}
      {addImage.isError && <FormAlert>{isApiError(addImage.error) ? addImage.error.message : "Could not upload that photo."}</FormAlert>}
      {deleteImage.isError && <FormAlert>Could not delete that photo. Please try again.</FormAlert>}

      {experience.images.length === 0 ? (
        <EmptyState icon={<Images />} title="No photos yet" description="Keep the moments you want to remember. JPEG or PNG, up to 10 MB." />
      ) : (
        <ul className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3" aria-label="Experience photos">
          {experience.images.map((p) => (
            <li key={p.id} className="flex flex-col gap-3 rounded-3xl bg-card p-3 shadow-soft ring-1 ring-border">
              {editing === p.id ? (
                <PhotoEditor experience={experience} photo={p} onDone={() => setEditing(null)} />
              ) : (
                <>
                  <a href={p.url} target="_blank" rel="noreferrer" aria-label={`Open photo${p.caption ? `: ${p.caption}` : ""} full size`}>
                    {/* eslint-disable-next-line @next/next/no-img-element -- same-origin, access-controlled file; next/image would bypass the API proxy */}
                    <img src={p.url} alt={p.caption ?? `Photo of ${experience.title}`} className="aspect-[4/3] w-full rounded-2xl object-cover" />
                  </a>
                  <div className="space-y-1 px-1">
                    {p.caption && <p className="text-sm">{p.caption}</p>}
                    {isCover(experience, p) && <p className="text-xs font-medium text-terracotta">Cover photo</p>}
                  </div>
                  <div className="flex flex-wrap gap-1">
                    <Button type="button" size="sm" variant="ghost" onClick={() => setEditing(p.id)}>
                      <Pencil aria-hidden /> Edit
                    </Button>
                    <ConfirmButton
                      size="sm"
                      label="Delete"
                      confirmLabel="Yes, delete photo"
                      disabled={deleteImage.isPending}
                      onConfirm={() => deleteImage.mutate(p.id)}
                    />
                  </div>
                </>
              )}
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
