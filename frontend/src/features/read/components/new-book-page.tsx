"use client";

import { ArrowLeft } from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { BookForm } from "./book-form";

export function NewBookPage() {
  const router = useRouter();
  return (
    <div className="mx-auto max-w-2xl">
      <Link href="/read" className="mb-4 inline-flex items-center gap-1 text-sm text-muted-foreground hover:text-foreground">
        <ArrowLeft className="size-4" aria-hidden /> Library
      </Link>
      <h1 className="mb-6 font-heading text-4xl font-semibold">Add a book</h1>
      <BookForm onSaved={(book) => router.push(`/read/${book.id}`)} onCancel={() => router.push("/read")} />
    </div>
  );
}
