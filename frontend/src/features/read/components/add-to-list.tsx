"use client";

import Link from "next/link";
import { useState } from "react";
import { FormAlert } from "@/components/common/form-alert";
import { SelectField } from "@/components/common/select-field";
import { Button } from "@/components/ui/button";
import { isApiError } from "@/lib/api/errors";
import { useListMutations, useLists } from "../hooks";

/** Adds a book to one of the reader's lists. Adding twice is harmless, so there is no "already in" state to track. */
export function AddToList({ bookId }: { bookId: string }) {
  const lists = useLists();
  const { add } = useListMutations();
  const [listId, setListId] = useState("");
  const [addedTo, setAddedTo] = useState<string | null>(null);

  if (lists.isPending) return null;
  if (!lists.data || lists.data.length === 0) {
    return (
      <p className="text-sm text-muted-foreground">
        Group books into themes or a to-read order with a{" "}
        <Link href="/read/lists" className="underline underline-offset-2 hover:text-terracotta">
          reading list
        </Link>
        .
      </p>
    );
  }

  return (
    <div className="space-y-2">
      <div className="flex flex-wrap items-end gap-2">
        <div className="min-w-48 flex-1">
          <SelectField
            label="Add to a reading list"
            value={listId}
            onChange={(e) => {
              setListId(e.target.value);
              setAddedTo(null);
            }}
          >
            <option value="">Choose a list</option>
            {lists.data.map((l) => (
              <option key={l.id} value={l.id}>
                {l.name}
              </option>
            ))}
          </SelectField>
        </div>
        <Button
          type="button"
          variant="secondary"
          disabled={!listId || add.isPending}
          onClick={() =>
            add.mutate(
              { id: listId, bookId },
              { onSuccess: (list) => setAddedTo(list.name) },
            )
          }
        >
          Add to list
        </Button>
      </div>
      {addedTo && (
        <p role="status" className="text-sm text-muted-foreground">
          Added to {addedTo}.
        </p>
      )}
      {add.isError && <FormAlert>{isApiError(add.error) ? add.error.message : "Could not add the book."}</FormAlert>}
    </div>
  );
}
