"use client";

import { ArrowLeft, FileQuestion, Pencil } from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { ConfirmButton } from "@/components/common/confirm-button";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { SelectField } from "@/components/common/select-field";
import { Button, buttonVariants } from "@/components/ui/button";
import { Label } from "@/components/ui/label";
import { Skeleton } from "@/components/ui/skeleton";
import { Textarea } from "@/components/ui/textarea";
import { isApiError } from "@/lib/api/errors";
import { cn } from "@/lib/utils";
import { toBookInput } from "../api";
import { formatDay, pageProgress } from "../format";
import { useBook, useDeleteBook, useSetProgress, useUpdateBook } from "../hooks";
import { REVIEW_MAX } from "../schemas";
import { STATUS_LABEL, type Book, type BookStatus } from "../types";
import { AddToList } from "./add-to-list";
import { BookCover } from "./book-cover";
import { BookForm } from "./book-form";
import { BookStatusBadge } from "./book-status-badge";
import { NotesPanel } from "./notes-panel";
import { ProgressBar } from "./progress-bar";
import { StarRating } from "./star-rating";

function messageFor(error: unknown): string {
  if (isApiError(error)) {
    if (error.status === 409) return "This book was changed somewhere else. Reload the page to see the latest version.";
    return error.message;
  }
  return "Something went wrong. Please try again.";
}

/** Keyed by the saved page so the field always starts from what the server last confirmed. */
function ProgressForm({ book }: { book: Book }) {
  const setProgress = useSetProgress(book.id);
  const [value, setValue] = useState(String(book.currentPage));
  const page = value.trim() === "" ? NaN : Number(value);
  const max = book.totalPages ?? 100_000;
  const invalid = !Number.isInteger(page) || page < 0 || page > max;

  return (
    <form
      className="space-y-2"
      onSubmit={(e) => {
        e.preventDefault();
        if (!invalid && page !== book.currentPage) setProgress.mutate(page);
      }}
    >
      <div className="flex flex-wrap items-end gap-2">
        <div className="space-y-1.5">
          <Label htmlFor="current-page">Current page</Label>
          <input
            id="current-page"
            inputMode="numeric"
            autoComplete="off"
            value={value}
            onChange={(e) => setValue(e.target.value)}
            aria-invalid={invalid || undefined}
            aria-describedby="current-page-hint"
            className="h-10 w-28 rounded-lg border border-input bg-transparent px-2.5 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50 aria-invalid:border-destructive"
          />
        </div>
        <Button type="submit" variant="secondary" disabled={invalid || page === book.currentPage || setProgress.isPending}>
          Save progress
        </Button>
      </div>
      <p id="current-page-hint" className={`text-xs ${invalid ? "font-medium text-destructive" : "text-muted-foreground"}`}>
        {invalid
          ? `Enter a page between 0 and ${max.toLocaleString("en")}.`
          : book.totalPages
            ? "Reaching the last page marks the book as completed."
            : "Add the number of pages to see a percentage."}
      </p>
      {setProgress.isError && <FormAlert>{messageFor(setProgress.error)}</FormAlert>}
    </form>
  );
}

function ReviewForm({ book }: { book: Book }) {
  const update = useUpdateBook(book.id);
  const [review, setReview] = useState(book.review ?? "");
  const dirty = review.trim() !== (book.review ?? "");

  return (
    <section aria-label="Rating and review" className="space-y-4">
      <h2 className="font-heading text-2xl font-semibold">Your rating and review</h2>
      <StarRating
        value={book.rating}
        disabled={update.isPending}
        onChange={(rating) => update.mutate(toBookInput(book, { rating }))}
      />
      <form
        className="space-y-2"
        onSubmit={(e) => {
          e.preventDefault();
          update.mutate(toBookInput(book, { review: review.trim() || undefined }));
        }}
      >
        <Label htmlFor="review">Review</Label>
        <Textarea
          id="review"
          rows={5}
          value={review}
          maxLength={REVIEW_MAX}
          placeholder="What stayed with you?"
          onChange={(e) => setReview(e.target.value)}
        />
        <Button type="submit" variant="secondary" disabled={!dirty || update.isPending}>
          Save review
        </Button>
      </form>
      {update.isError && <FormAlert>{messageFor(update.error)}</FormAlert>}
    </section>
  );
}

function BookView({ book }: { book: Book }) {
  const router = useRouter();
  const [editing, setEditing] = useState(false);
  const update = useUpdateBook(book.id);
  const remove = useDeleteBook();

  if (editing) {
    return (
      <div className="mx-auto max-w-2xl">
        <h1 className="mb-6 font-heading text-3xl font-semibold">Edit book</h1>
        <BookForm book={book} onSaved={() => setEditing(false)} onCancel={() => setEditing(false)} />
      </div>
    );
  }

  return (
    <div className="space-y-10">
      <Link href="/read" className="inline-flex items-center gap-1 text-sm text-muted-foreground hover:text-foreground">
        <ArrowLeft className="size-4" aria-hidden /> Library
      </Link>

      <header className="flex flex-col gap-6 sm:flex-row">
        <BookCover url={book.coverUrl} title={book.title} className="w-36 shrink-0" />
        <div className="min-w-0 flex-1 space-y-3">
          <h1 className="font-heading text-4xl leading-tight font-semibold">{book.title}</h1>
          {book.author && <p className="text-lg text-muted-foreground">{book.author}</p>}
          <div className="flex flex-wrap items-center gap-2 text-sm text-muted-foreground">
            <BookStatusBadge status={book.status} />
            {book.category && <span>{book.category}</span>}
            {book.startedOn && <span>Started {formatDay(book.startedOn)}</span>}
            {book.finishedOn && <span>Finished {formatDay(book.finishedOn)}</span>}
          </div>
          <div className="flex flex-wrap gap-2 pt-2">
            <Button type="button" variant="secondary" onClick={() => setEditing(true)}>
              <Pencil aria-hidden /> Edit details
            </Button>
            <ConfirmButton
              label="Delete book"
              confirmLabel="Yes, delete this book"
              disabled={remove.isPending}
              onConfirm={() => remove.mutate(book.id, { onSuccess: () => router.push("/read") })}
            />
          </div>
          {remove.isError && <FormAlert>{messageFor(remove.error)}</FormAlert>}
        </div>
      </header>

      <section aria-label="Progress" className="space-y-4 rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
        <h2 className="font-heading text-2xl font-semibold">Progress</h2>
        <div className="space-y-1.5">
          <ProgressBar percent={book.progressPercent} label={`Progress in ${book.title}`} />
          <p className="text-sm text-muted-foreground">
            {book.progressPercent !== undefined && `${book.progressPercent}% · `}
            {pageProgress(book.currentPage, book.totalPages)}
          </p>
        </div>
        <div className="grid gap-5 sm:grid-cols-2">
          <ProgressForm key={book.currentPage} book={book} />
          <div className="space-y-2">
            <SelectField
              label="Status"
              value={book.status}
              disabled={update.isPending}
              onChange={(e) => update.mutate(toBookInput(book, { status: e.target.value as BookStatus }))}
            >
              {(Object.keys(STATUS_LABEL) as BookStatus[]).map((s) => (
                <option key={s} value={s}>
                  {STATUS_LABEL[s]}
                </option>
              ))}
            </SelectField>
            {update.isError && <FormAlert>{messageFor(update.error)}</FormAlert>}
          </div>
        </div>
      </section>

      <ReviewForm key={book.id} book={book} />

      <NotesPanel bookId={book.id} />

      <section aria-label="Reading lists" className="rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
        <AddToList bookId={book.id} />
      </section>
    </div>
  );
}

export function BookDetail({ id }: { id: string }) {
  const { data: book, error, isPending, refetch } = useBook(id);

  if (isPending) {
    return (
      <div className="space-y-5" aria-busy="true" aria-label="Loading book">
        <Skeleton className="h-10 w-2/3" />
        <Skeleton className="h-48 w-full rounded-3xl" />
      </div>
    );
  }

  if (error || !book) {
    const notFound = isApiError(error) && error.status === 404;
    return (
      <div className="mx-auto max-w-lg py-16">
        <EmptyState
          icon={<FileQuestion />}
          title={notFound ? "We cannot find that book" : "Something went wrong"}
          description={notFound ? "It may have been deleted, or it belongs to someone else." : "Check your connection and try again."}
          action={
            notFound ? (
              <Link href="/read" className={cn(buttonVariants({ variant: "secondary" }), "mt-1")}>
                Back to your library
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

  // Keyed by id so opening another book always starts from that book's state.
  return <BookView key={book.id} book={book} />;
}
