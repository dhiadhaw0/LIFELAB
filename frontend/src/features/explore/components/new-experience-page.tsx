"use client";

import { ArrowLeft } from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { ExperienceForm } from "./experience-form";

export function NewExperiencePage() {
  const router = useRouter();
  return (
    <div className="mx-auto max-w-2xl">
      <Link href="/explore" className="mb-4 inline-flex items-center gap-1 text-sm text-muted-foreground hover:text-foreground">
        <ArrowLeft className="size-4" aria-hidden /> Journal
      </Link>
      <h1 className="mb-6 font-heading text-4xl font-semibold">New experience</h1>
      <ExperienceForm onSaved={(e) => router.push(`/explore/${e.id}`)} onCancel={() => router.push("/explore")} />
    </div>
  );
}
