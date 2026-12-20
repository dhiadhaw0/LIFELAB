"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { useForm, useWatch } from "react-hook-form";
import { FormAlert } from "@/components/common/form-alert";
import { SelectField } from "@/components/common/select-field";
import { TextField } from "@/components/common/text-field";
import { Button } from "@/components/ui/button";
import { CoverPicker } from "@/features/write/components/cover-picker";
import { isApiError } from "@/lib/api/errors";
import { fileIdFromUrl, readApi, toBookInput } from "../api";
import { useBookCategories, useCreateBook, useUpdateBook } from "../hooks";
import { blankToUndefined, bookSchema, intOrUndefined, type BookFormValues } from "../schemas";
import { STATUS_LABEL, type Book, type BookInput, type BookStatus } from "../types";

const STATUSES: BookStatus[] = ["PLANNED", "READING", "COMPLETED"];

function messageFor(error: unknown): string {
  if (isApiError(error)) {
    if (error.status === 409) return "This book was changed somewhere else. Reload the page to see the latest version, then try again.";
    return error.message;
  }
  return "Could not save the book. Please try again.";
}

/**
 * Create or edit a book. Editing keeps the rating and review (they are edited on the book page) by building the
 * full PUT body from the book as the server last returned it.
 */
export function BookForm({ book, onSaved, onCancel }: { book?: Book; onSaved: (book: Book) => void; onCancel?: () => void }) {
  const categories = useBookCategories();
  const create = useCreateBook();
  const update = useUpdateBook(book?.id ?? "");
  const [cover, setCover] = useState<{ id: string | undefined; url: string | undefined }>({
    id: fileIdFromUrl(book?.coverUrl),
    url: book?.coverUrl,
  });

  const {
    register,
    handleSubmit,
    control,
    formState: { errors },
  } = useForm<BookFormValues>({
    resolver: zodResolver(bookSchema),
    defaultValues: {
      title: book?.title ?? "",
      author: book?.author ?? "",
      category: book?.category ?? "",
      totalPages: book?.totalPages ? String(book.totalPages) : "",
      status: book?.status ?? "PLANNED",
      startedOn: book?.startedOn ?? "",
      finishedOn: book?.finishedOn ?? "",
    },
  });
  const status = useWatch({ control, name: "status" });
  const mutation = book ? update : create;

  function onSubmit(v: BookFormValues) {
    const fields: Partial<BookInput> = {
      title: v.title,
      author: blankToUndefined(v.author),
      category: blankToUndefined(v.category),
      totalPages: intOrUndefined(v.totalPages),
      status: v.status,
      startedOn: v.status === "PLANNED" ? undefined : blankToUndefined(v.startedOn),
      finishedOn: v.status === "COMPLETED" ? blankToUndefined(v.finishedOn) : undefined,
      coverFileId: cover.id,
    };
    const input: BookInput = book ? toBookInput(book, fields) : { title: v.title, ...fields };
    mutation.mutate(input, { onSuccess: onSaved });
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-6">
      {mutation.isError && <FormAlert>{messageFor(mutation.error)}</FormAlert>}

      <div className="grid gap-5 sm:grid-cols-2">
        <div className="sm:col-span-2">
          <TextField label="Title" autoComplete="off" error={errors.title?.message} {...register("title")} />
        </div>
        <TextField label="Author" autoComplete="off" error={errors.author?.message} {...register("author")} />
        <div>
          <TextField
            label="Category"
            autoComplete="off"
            list="book-categories"
            hint="Anything you like, such as Fiction or History."
            error={errors.category?.message}
            {...register("category")}
          />
          <datalist id="book-categories">
            {categories.data?.map((c) => (
              <option key={c.category} value={c.category} />
            ))}
          </datalist>
        </div>
        <TextField label="Pages" inputMode="numeric" autoComplete="off" error={errors.totalPages?.message} {...register("totalPages")} />
        <SelectField label="Status" {...register("status")}>
          {STATUSES.map((s) => (
            <option key={s} value={s}>
              {STATUS_LABEL[s]}
            </option>
          ))}
        </SelectField>
        {status !== "PLANNED" && (
          <TextField label="Started on" type="date" error={errors.startedOn?.message} {...register("startedOn")} />
        )}
        {status === "COMPLETED" && (
          <TextField label="Finished on" type="date" error={errors.finishedOn?.message} {...register("finishedOn")} />
        )}
      </div>

      <CoverPicker
        coverUrl={cover.url}
        upload={readApi.uploadCover}
        alt="Current book cover"
        imageClassName="aspect-[2/3] h-48 rounded-xl object-cover"
        onChange={(file) => setCover({ id: file?.id, url: file?.url })}
        disabled={mutation.isPending}
      />

      <div className="flex flex-wrap gap-2">
        <Button type="submit" disabled={mutation.isPending}>
          {mutation.isPending ? "Saving…" : book ? "Save changes" : "Add to library"}
        </Button>
        {onCancel && (
          <Button type="button" variant="ghost" onClick={onCancel}>
            Cancel
          </Button>
        )}
      </div>
    </form>
  );
}
