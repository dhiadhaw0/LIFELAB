"use client";

import { Pencil, Pin, PinOff } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { ConfirmButton } from "@/components/common/confirm-button";
import { FormAlert } from "@/components/common/form-alert";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { isApiError } from "@/lib/api/errors";
import { useIdeaMutations } from "../hooks";
import { AREA_LABEL, IDEA_STATUSES, IDEA_STATUS_LABEL, type Idea, type IdeaStatus } from "../types";
import { IdeaForm } from "./idea-form";

/** One idea in the box: move it along, pin it, edit it, or let it go. */
export function IdeaCard({ idea }: { idea: Idea }) {
  const { setStatus, pin, remove } = useIdeaMutations();
  const [editing, setEditing] = useState(false);
  const failed = setStatus.error ?? pin.error ?? remove.error;

  if (editing) {
    return (
      <li className="rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
        <IdeaForm idea={idea} onSaved={() => setEditing(false)} onCancel={() => setEditing(false)} />
      </li>
    );
  }

  return (
    <li className="flex flex-col gap-3 rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0 space-y-1">
          <h2 className="font-heading text-lg font-semibold break-words">{idea.title}</h2>
          <div className="flex flex-wrap items-center gap-2">
            {idea.pinned && <Badge className="border-0 bg-terracotta/15 text-terracotta-ink">Pinned</Badge>}
            {idea.area && <Badge className="border-0 bg-sand text-muted-foreground">{AREA_LABEL[idea.area]}</Badge>}
          </div>
        </div>
        <Button
          type="button"
          variant="ghost"
          size="icon"
          aria-label={idea.pinned ? `Unpin ${idea.title}` : `Pin ${idea.title}`}
          aria-pressed={idea.pinned}
          disabled={pin.isPending}
          onClick={() => pin.mutate({ id: idea.id, pinned: !idea.pinned })}
        >
          {idea.pinned ? <PinOff aria-hidden /> : <Pin aria-hidden />}
        </Button>
      </div>
      {idea.note && <p className="text-sm whitespace-pre-line text-muted-foreground">{idea.note}</p>}
      {failed && <FormAlert>{isApiError(failed) ? failed.message : "Something went wrong. Please try again."}</FormAlert>}
      <div className="mt-auto flex flex-wrap items-center gap-2">
        <label className="sr-only" htmlFor={`status-${idea.id}`}>
          Status of {idea.title}
        </label>
        <select
          id={`status-${idea.id}`}
          value={idea.status}
          disabled={setStatus.isPending}
          onChange={(e) => setStatus.mutate({ id: idea.id, status: e.target.value as IdeaStatus })}
          className="h-9 rounded-lg border border-input bg-transparent px-2 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50"
        >
          {IDEA_STATUSES.map((s) => (
            <option key={s} value={s}>
              {IDEA_STATUS_LABEL[s]}
            </option>
          ))}
        </select>
        <Button type="button" variant="ghost" size="sm" onClick={() => setEditing(true)} aria-label={`Edit ${idea.title}`}>
          <Pencil aria-hidden /> Edit
        </Button>
        <ConfirmButton size="sm" label="Delete" onConfirm={() => remove.mutate(idea.id)} disabled={remove.isPending} />
        {idea.area && (
          <Link href={`/${idea.area.toLowerCase()}`} className="ml-auto text-sm font-medium text-terracotta underline-offset-4 hover:underline">
            Go to {AREA_LABEL[idea.area]}
          </Link>
        )}
      </div>
    </li>
  );
}
