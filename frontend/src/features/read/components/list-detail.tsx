"use client";

import { ArrowDown, ArrowLeft, ArrowUp, FileQuestion, Library, Pencil, X } from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { ConfirmButton } from "@/components/common/confirm-button";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { Button, buttonVariants } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { isApiError } from "@/lib/api/errors";
import { cn } from "@/lib/utils";
import { plural } from "../format";
import { useList, useListMutations } from "../hooks";
import type { ReadingList } from "../types";
import { BookCard } from "./book-card";
import { ListForm } from "./lists-page";

/** The new book order after moving `index` one step up (-1) or down (+1); unchanged at the ends. */
export function move(ids: string[], index: number, by: -1 | 1): string[] {
  const to = index + by;
  if (to < 0 || to >= ids.length) return ids;
  const next = [...ids];
  [next[index], next[to]] = [next[to], next[index]];
  return next;
}

function ListView({ list }: { list: ReadingList }) {
  const router = useRouter();
  const [editing, setEditing] = useState(false);
  const { update, remove, removeBook, reorder } = useListMutations();
  const ids = list.books.map((b) => b.id);
  const busy = reorder.isPending || removeBook.isPending;
  const error = reorder.error ?? removeBook.error ?? remove.error;

  return (
    <div className="space-y-8">
      <Link href="/read/lists" className="inline-flex items-center gap-1 text-sm text-muted-foreground hover:text-foreground">
        <ArrowLeft className="size-4" aria-hidden /> Reading lists
      </Link>

      {editing ? (
        <div className="max-w-xl rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
          <ListForm
            initial={{ name: list.name, description: list.description }}
            submitLabel="Save"
            pending={update.isPending}
            error={update.error}
            onCancel={() => setEditing(false)}
            onSubmit={(input) => update.mutate({ id: list.id, input }, { onSuccess: () => setEditing(false) })}
          />
        </div>
      ) : (
        <header className="space-y-2">
          <h1 className="font-heading text-4xl font-semibold">{list.name}</h1>
          {list.description && <p className="max-w-2xl text-muted-foreground">{list.description}</p>}
          <p className="text-sm text-muted-foreground">{plural(list.bookCount, "book")}</p>
          <div className="flex flex-wrap gap-2 pt-2">
            <Button type="button" variant="secondary" onClick={() => setEditing(true)}>
              <Pencil aria-hidden /> Rename
            </Button>
            <ConfirmButton
              label="Delete list"
              confirmLabel="Yes, delete this list"
              disabled={remove.isPending}
              onConfirm={() => remove.mutate(list.id, { onSuccess: () => router.push("/read/lists") })}
            />
          </div>
          <p className="text-xs text-muted-foreground">Deleting a list never deletes its books.</p>
        </header>
      )}

      {error && <FormAlert>{isApiError(error) ? error.message : "Something went wrong."}</FormAlert>}

      {list.books.length === 0 ? (
        <EmptyState
          icon={<Library />}
          title="This list is empty"
          description="Open a book and use “Add to a reading list”."
          action={
            <Link href="/read" className={cn(buttonVariants({ variant: "secondary" }), "mt-1")}>
              Browse your library
            </Link>
          }
        />
      ) : (
        <ol className="space-y-3" aria-label={`Books in ${list.name}`}>
          {list.books.map((b, i) => (
            <li key={b.id} className="flex items-stretch gap-2">
              <span className="w-6 pt-5 text-right text-sm text-muted-foreground tabular-nums" aria-hidden>
                {i + 1}
              </span>
              <ul className="min-w-0 flex-1">
                <BookCard
                  book={b}
                  actions={
                    <div className="flex flex-wrap gap-1">
                      <Button
                        type="button"
                        size="sm"
                        variant="ghost"
                        aria-label={`Move ${b.title} up`}
                        disabled={busy || i === 0}
                        onClick={() => reorder.mutate({ id: list.id, bookIds: move(ids, i, -1) })}
                      >
                        <ArrowUp aria-hidden />
                      </Button>
                      <Button
                        type="button"
                        size="sm"
                        variant="ghost"
                        aria-label={`Move ${b.title} down`}
                        disabled={busy || i === list.books.length - 1}
                        onClick={() => reorder.mutate({ id: list.id, bookIds: move(ids, i, 1) })}
                      >
                        <ArrowDown aria-hidden />
                      </Button>
                      <Button
                        type="button"
                        size="sm"
                        variant="ghost"
                        aria-label={`Remove ${b.title} from this list`}
                        disabled={busy}
                        onClick={() => removeBook.mutate({ id: list.id, bookId: b.id })}
                      >
                        <X aria-hidden /> Remove
                      </Button>
                    </div>
                  }
                />
              </ul>
            </li>
          ))}
        </ol>
      )}
    </div>
  );
}

export function ListDetail({ id }: { id: string }) {
  const { data: list, error, isPending, refetch } = useList(id);

  if (isPending) return <Skeleton className="h-40 rounded-3xl" aria-busy="true" aria-label="Loading list" />;

  if (error || !list) {
    const notFound = isApiError(error) && error.status === 404;
    return (
      <div className="mx-auto max-w-lg py-16">
        <EmptyState
          icon={<FileQuestion />}
          title={notFound ? "We cannot find that list" : "Something went wrong"}
          description={notFound ? "It may have been deleted, or it belongs to someone else." : "Check your connection and try again."}
          action={
            notFound ? (
              <Link href="/read/lists" className={cn(buttonVariants({ variant: "secondary" }), "mt-1")}>
                Back to your lists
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

  return <ListView key={list.id} list={list} />;
}
