"use client";

import type { ReactNode } from "react";
import { Skeleton } from "@/components/ui/skeleton";
import { useSession } from "@/features/auth/hooks";
import { VisibilityToggle } from "@/features/connect/components/visibility-toggle";
import { AvatarUploader } from "./avatar-uploader";
import { DeleteAccount } from "./delete-account";
import { PasswordForm } from "./password-form";
import { ProfileForm } from "./profile-form";

function Section({ title, description, children, danger }: { title: string; description?: string; children: ReactNode; danger?: boolean }) {
  return (
    <section
      aria-labelledby={`${title}-h`.replace(/\s+/g, "-")}
      className={`rounded-3xl bg-card p-6 shadow-soft ring-1 sm:p-8 ${danger ? "ring-destructive/30" : "ring-border"}`}
    >
      <h2 id={`${title}-h`.replace(/\s+/g, "-")} className={`font-heading text-2xl font-semibold ${danger ? "text-destructive" : ""}`}>
        {title}
      </h2>
      {description && <p className="mt-1 mb-6 text-sm text-muted-foreground">{description}</p>}
      {!description && <div className="mb-6" />}
      {children}
    </section>
  );
}

export function SettingsView() {
  const { data: user } = useSession();
  if (!user) return <Skeleton className="h-96 max-w-2xl rounded-3xl" />;

  return (
    <div className="max-w-2xl space-y-6">
      <Section title="Profile" description="How you appear in LIFELAB.">
        <div className="space-y-8">
          <AvatarUploader user={user} />
          <ProfileForm user={user} />
        </div>
      </Section>
      <Section title="Privacy" description="Who can find you in Connect.">
        <VisibilityToggle user={user} />
      </Section>
      <Section title="Account" description={`Signed in as ${user.email}.`}>
        <h3 className="mb-4 text-sm font-medium">Change password</h3>
        <PasswordForm />
      </Section>
      <Section title="Danger zone" danger>
        <DeleteAccount />
      </Section>
    </div>
  );
}
