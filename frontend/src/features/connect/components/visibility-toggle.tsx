"use client";

import Link from "next/link";
import { FormAlert } from "@/components/common/form-alert";
import type { CurrentUser } from "@/features/auth/types";
import { isApiError } from "@/lib/api/errors";
import { useSetVisibility } from "../hooks";
import { profileHref } from "../types";

/** Settings: whether other people can find this profile. Private until the user says otherwise. */
export function VisibilityToggle({ user }: { user: CurrentUser }) {
  const set = useSetVisibility();
  return (
    <div className="space-y-3">
      {set.isError && <FormAlert>{isApiError(set.error) ? set.error.message : "Could not change your privacy setting."}</FormAlert>}
      <div className="flex items-start gap-3">
        <input
          id="public-profile"
          type="checkbox"
          aria-describedby="public-profile-hint"
          checked={user.publicProfile}
          disabled={set.isPending}
          onChange={(e) => set.mutate(e.target.checked)}
          className="mt-1 size-4 accent-[var(--color-terracotta)]"
        />
        <div>
          <label htmlFor="public-profile" className="block text-sm font-medium">
            Make my profile public
          </label>
          <p id="public-profile-hint" className="text-sm text-muted-foreground">
            Others can find you, follow you and see your name, picture, bio and the articles and experiences you chose to publish. Your e-mail address is never shown, and
            everything else stays private. You can turn this off at any time.
          </p>
        </div>
      </div>
      {user.publicProfile && (
        <Link href={profileHref(user.id)} className="text-sm font-medium text-terracotta underline-offset-4 hover:underline">
          View my public profile
        </Link>
      )}
    </div>
  );
}
