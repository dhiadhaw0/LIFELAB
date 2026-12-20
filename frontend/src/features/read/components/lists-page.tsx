"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { ListPlus, ListTree } from "lucide-react";
import Link from "next/link";
import { useForm } from "react-hook-form";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { PageHeader } from "@/components/common/page-header";
import { TextField } from "@/components/common/text-field";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { isApiError } from "@/lib/api/errors";
import { plural } from "../format";
import { useListMutations, useLists } from "../hooks";
import { blankToUndefined, listSchema, type ListFormValues } from "../schemas";

export function ListForm({
  initial,
  submitLabel,
  pending,
  error,
  onSubmit,
  onCancel,
}: {
  initial?: { name: string; description?: string };
  submitLabel: string;
  pending: boolean;
  error: unknown;
  onSubmit: (input: { name: string; description?: string }) => void;
  onCancel?: () => void;
}) {
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<ListFormValues>({
    resolver: zodResolver(listSchema),
    defaultValues: { name: initial?.name ?? "", description: initial?.description ?? "" },
  });

  return (
    <form
      noValidate
      className="space-y-3"
      onSubmit={handleSubmit((v) => {
        onSubmit({ name: v.name, description: blankToUndefined(v.description) });
        if (!initial) reset({ name: "", description: "" });
      })}
    >
      {error != null && (
        <FormAlert>
          {isApiError(error) && error.status === 409 ? "You already have a list with that name." : isApiError(error) ? error.message : "Could not save the list."}
        </FormAlert>
      )}
      <TextField label="List name" autoComplete="off" error={errors.name?.message} {...register("name")} />
      <TextField label="Description (optional)" autoComplete="off" error={errors.description?.message} {...register("description")} />
      <div className="flex gap-2">
        <Button type="submit" size="sm" disabled={pending}>
          {submitLabel}
        </Button>
        {onCancel && (
          <Button type="button" size="sm" variant="ghost" onClick={onCancel}>
            Cancel
          </Button>
        )}
      </div>
    </form>
  );
}

export function ListsPage() {
  const lists = useLists();
  const { create } = useListMutations();

  return (
    <>
      <PageHeader
        eyebrow="Read"
        title="Reading lists"
        description="Group books by theme, or put them in the order you plan to read them."
      />

      <section aria-label="New reading list" className="mb-10 max-w-xl rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
        <h2 className="mb-3 flex items-center gap-2 font-heading text-lg font-semibold">
          <ListPlus className="size-5 text-terracotta" aria-hidden /> New list
        </h2>
        <ListForm submitLabel="Create list" pending={create.isPending} error={create.error} onSubmit={(input) => create.mutate(input)} />
      </section>

      {lists.isPending && <Skeleton className="h-24 rounded-3xl" aria-busy="true" aria-label="Loading your lists" />}
      {lists.isError && <FormAlert>Could not load your lists. Please try again.</FormAlert>}
      {lists.data && lists.data.length === 0 && (
        <EmptyState icon={<ListTree />} title="No reading lists yet" description="Create one above, then add books from their pages." />
      )}
      {lists.data && lists.data.length > 0 && (
        <ul className="grid gap-4 md:grid-cols-2" aria-label="Reading lists">
          {lists.data.map((l) => (
            <li key={l.id}>
              <Link
                href={`/read/lists/${l.id}`}
                className="block rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border transition hover:ring-terracotta/40 focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none"
              >
                <h3 className="font-heading text-xl font-semibold">{l.name}</h3>
                {l.description && <p className="mt-1 line-clamp-2 text-sm text-muted-foreground">{l.description}</p>}
                <p className="mt-3 text-xs text-muted-foreground">{plural(l.bookCount, "book")}</p>
              </Link>
            </li>
          ))}
        </ul>
      )}
    </>
  );
}
