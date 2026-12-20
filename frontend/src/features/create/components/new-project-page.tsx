"use client";

import { ArrowLeft } from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { ProjectForm } from "./project-form";

export function NewProjectPage() {
  const router = useRouter();
  return (
    <div className="mx-auto max-w-2xl">
      <Link href="/create" className="mb-4 inline-flex items-center gap-1 text-sm text-muted-foreground hover:text-foreground">
        <ArrowLeft className="size-4" aria-hidden /> Workshop
      </Link>
      <h1 className="mb-6 font-heading text-4xl font-semibold">New project</h1>
      <ProjectForm onSaved={(project) => router.push(`/create/${project.id}`)} onCancel={() => router.push("/create")} />
    </div>
  );
}
