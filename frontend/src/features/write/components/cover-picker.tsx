"use client";

import { ImagePlus, Trash2 } from "lucide-react";
import { useRef, useState } from "react";
import { FormAlert } from "@/components/common/form-alert";
import { Button } from "@/components/ui/button";
import { isApiError } from "@/lib/api/errors";
import { validateImageFile } from "@/lib/image-file";
import { writeApi } from "../api";

export const COVER_MAX_BYTES = 10 * 1024 * 1024;

export function CoverPicker({
  coverUrl,
  onChange,
  disabled,
  upload = writeApi.uploadCover,
  alt = "Current cover",
  imageClassName = "aspect-[16/7] max-h-48 w-full rounded-2xl object-cover",
}: {
  coverUrl: string | undefined;
  /** Called with the stored file (or null when removed). The post itself is saved by the editor's autosave. */
  onChange: (file: { id: string; url: string } | null) => void;
  disabled?: boolean;
  /** Stores the chosen image; defaults to the post cover endpoint. */
  upload?: (file: File) => Promise<{ id: string; url: string }>;
  alt?: string;
  imageClassName?: string;
}) {
  const input = useRef<HTMLInputElement>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function pick(file: File | undefined) {
    if (!file) return;
    const problem = validateImageFile(file, COVER_MAX_BYTES);
    if (problem) {
      setError(problem);
      return;
    }
    setError(null);
    setBusy(true);
    try {
      onChange(await upload(file));
    } catch (e) {
      setError(isApiError(e) ? e.message : "Could not upload that image.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="space-y-2">
      <p className="text-sm leading-none font-medium">Cover image</p>
      {coverUrl && (
        // eslint-disable-next-line @next/next/no-img-element -- same-origin, access-controlled file; next/image would bypass the API proxy
        <img src={coverUrl} alt={alt} className={imageClassName} />
      )}
      <div className="flex flex-wrap gap-2">
        <Button type="button" variant="secondary" disabled={disabled || busy} onClick={() => input.current?.click()}>
          <ImagePlus aria-hidden /> {busy ? "Uploading…" : coverUrl ? "Replace cover" : "Add cover"}
        </Button>
        {coverUrl && (
          <Button type="button" variant="ghost" disabled={disabled || busy} onClick={() => onChange(null)}>
            <Trash2 aria-hidden /> Remove
          </Button>
        )}
      </div>
      <input
        ref={input}
        type="file"
        accept="image/jpeg,image/png"
        className="sr-only"
        aria-label="Cover image file"
        tabIndex={-1}
        onChange={(e) => {
          void pick(e.target.files?.[0]);
          e.target.value = "";
        }}
      />
      <p className="text-xs text-muted-foreground">JPEG or PNG, up to 10 MB.</p>
      {error && <FormAlert>{error}</FormAlert>}
    </div>
  );
}
