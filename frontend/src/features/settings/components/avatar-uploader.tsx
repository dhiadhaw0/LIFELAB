"use client";

import { Camera, Trash2 } from "lucide-react";
import { useEffect, useRef, useState } from "react";
import { FormAlert } from "@/components/common/form-alert";
import { UserAvatar } from "@/components/common/user-avatar";
import { Button } from "@/components/ui/button";
import { isApiError } from "@/lib/api/errors";
import type { CurrentUser } from "@/features/auth/types";
import { validateAvatarFile } from "../avatar-file";
import { useRemoveAvatar, useUploadAvatar } from "../hooks";

export function AvatarUploader({ user }: { user: CurrentUser }) {
  const input = useRef<HTMLInputElement>(null);
  const upload = useUploadAvatar();
  const remove = useRemoveAvatar();
  const [error, setError] = useState<string | null>(null);
  const [preview, setPreview] = useState<string | null>(null);

  // Object URLs hold memory until revoked.
  useEffect(() => () => {
    if (preview) URL.revokeObjectURL(preview);
  }, [preview]);

  function onPick(file: File | undefined) {
    if (!file) return;
    const problem = validateAvatarFile(file);
    if (problem) {
      setError(problem);
      return;
    }
    setError(null);
    setPreview(URL.createObjectURL(file));
    upload.mutate(file, {
      onSuccess: () => setPreview(null),
      onError: (e) => {
        setPreview(null);
        setError(isApiError(e) ? e.message : "Could not upload that image.");
      },
    });
  }

  const busy = upload.isPending || remove.isPending;

  return (
    <div className="space-y-3">
      <div className="flex items-center gap-5">
        <UserAvatar name={user.displayName} src={preview ?? user.avatarUrl} className="size-20 text-2xl" />
        <div className="flex flex-wrap gap-2">
          <Button type="button" variant="secondary" disabled={busy} onClick={() => input.current?.click()}>
            <Camera aria-hidden /> {upload.isPending ? "Uploading…" : user.avatarUrl ? "Change photo" : "Upload photo"}
          </Button>
          {user.avatarUrl && (
            <Button
              type="button"
              variant="ghost"
              disabled={busy}
              onClick={() => {
                setError(null);
                remove.mutate(undefined, {
                  onError: (e) => setError(isApiError(e) ? e.message : "Could not remove the photo."),
                });
              }}
            >
              <Trash2 aria-hidden /> Remove
            </Button>
          )}
        </div>
      </div>
      <input
        ref={input}
        type="file"
        accept="image/jpeg,image/png"
        className="sr-only"
        aria-label="Profile photo file"
        tabIndex={-1}
        onChange={(e) => {
          onPick(e.target.files?.[0]);
          e.target.value = ""; // allow re-selecting the same file
        }}
      />
      <p className="text-xs text-muted-foreground">JPEG or PNG, up to 5 MB. It is cropped to a square.</p>
      {error && <FormAlert>{error}</FormAlert>}
    </div>
  );
}
