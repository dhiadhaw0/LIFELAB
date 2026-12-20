"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { Check, ChevronLeft, ChevronRight, ExternalLink, Link2, Undo2 } from "lucide-react";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { ConfirmButton } from "@/components/common/confirm-button";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { PageHeader } from "@/components/common/page-header";
import { TextField } from "@/components/common/text-field";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { isApiError } from "@/lib/api/errors";
import { useLinkMutations, useLinks } from "../hooks";
import { blankToUndefined, linkSchema, type LinkFormValues } from "../schemas";
import type { SavedLink } from "../types";

const PAGE_SIZE = 20;
const TABS: { value: boolean | undefined; label: string }[] = [
  { value: undefined, label: "All" },
  { value: false, label: "To read" },
  { value: true, label: "Read" },
];

function LinkRow({ link }: { link: SavedLink }) {
  const { update, remove } = useLinkMutations();
  return (
    <li className="rounded-2xl bg-card p-4 shadow-soft ring-1 ring-border">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div className="min-w-0 flex-1">
          {/* Links open in a new tab and never leak the referrer or opener; the destination is not ours to vouch for. */}
          <a
            href={link.url}
            target="_blank"
            rel="noopener noreferrer nofollow"
            className={`inline-flex max-w-full items-center gap-1.5 font-medium hover:text-terracotta ${link.read ? "text-muted-foreground line-through" : ""}`}
          >
            <span className="truncate">{link.title}</span>
            <ExternalLink className="size-3.5 shrink-0" aria-hidden />
            <span className="sr-only">(opens in a new tab)</span>
          </a>
          <p className="truncate text-xs text-muted-foreground">{link.host}</p>
          {link.note && <p className="mt-1 text-sm">{link.note}</p>}
        </div>
        <div className="flex gap-1">
          <Button
            type="button"
            size="sm"
            variant="ghost"
            disabled={update.isPending}
            onClick={() => update.mutate({ id: link.id, input: { title: link.title, note: link.note, read: !link.read } })}
          >
            {link.read ? <Undo2 aria-hidden /> : <Check aria-hidden />} {link.read ? "Mark as to read" : "Mark as read"}
          </Button>
          <ConfirmButton size="sm" label="Remove" confirmLabel="Yes, remove" disabled={remove.isPending} onConfirm={() => remove.mutate(link.id)} />
        </div>
      </div>
      {update.isError && (
        <div className="mt-2">
          <FormAlert>{isApiError(update.error) ? update.error.message : "Could not update the link."}</FormAlert>
        </div>
      )}
    </li>
  );
}

export function LinksPage() {
  const [read, setRead] = useState<boolean | undefined>(undefined);
  const [page, setPage] = useState(0);
  const links = useLinks({ read, page, size: PAGE_SIZE });
  const { save } = useLinkMutations();
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<LinkFormValues>({ resolver: zodResolver(linkSchema), defaultValues: { url: "", title: "", note: "" } });
  const data = links.data;

  function onSubmit(v: LinkFormValues) {
    save.mutate(
      { url: v.url, title: blankToUndefined(v.title), note: blankToUndefined(v.note) },
      { onSuccess: () => reset({ url: "", title: "", note: "" }) },
    );
  }

  return (
    <>
      <PageHeader
        eyebrow="Read"
        title="Saved links"
        description="Articles and pages to read later. Links are stored as you paste them; LIFELAB never opens them on your behalf."
      />

      <section aria-label="Save a link" className="mb-10 max-w-xl rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
        <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-3">
          {save.isError && (
            <FormAlert>
              {isApiError(save.error) && save.error.status === 409
                ? "You have already saved that link."
                : isApiError(save.error)
                  ? save.error.message
                  : "Could not save the link."}
            </FormAlert>
          )}
          <TextField label="Link" type="url" autoComplete="off" placeholder="https://" error={errors.url?.message} {...register("url")} />
          <TextField
            label="Title (optional)"
            autoComplete="off"
            hint="Defaults to the site name."
            error={errors.title?.message}
            {...register("title")}
          />
          <TextField label="Note (optional)" autoComplete="off" error={errors.note?.message} {...register("note")} />
          <Button type="submit" disabled={save.isPending}>
            Save link
          </Button>
        </form>
      </section>

      <div role="tablist" aria-label="Link status" className="mb-5 flex gap-1 rounded-xl bg-sand/70 p-1 sm:w-fit">
        {TABS.map((t) => (
          <button
            key={t.label}
            role="tab"
            type="button"
            aria-selected={read === t.value}
            onClick={() => {
              setRead(t.value);
              setPage(0);
            }}
            className={`flex-1 rounded-lg px-4 py-1.5 text-sm font-medium transition sm:flex-none ${
              read === t.value ? "bg-card shadow-soft" : "text-muted-foreground hover:text-foreground"
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {links.isPending && <Skeleton className="h-24 rounded-2xl" aria-busy="true" aria-label="Loading your links" />}
      {links.isError && <FormAlert>Could not load your links. Please try again.</FormAlert>}
      {data && data.items.length === 0 && (
        <EmptyState
          icon={<Link2 />}
          title={read === undefined ? "No saved links yet" : "Nothing here"}
          description={read === undefined ? "Paste an article address above to keep it for later." : "Try another filter."}
        />
      )}
      {data && data.items.length > 0 && (
        <div className={links.isPlaceholderData ? "opacity-60 transition-opacity" : "transition-opacity"}>
          <ul className="space-y-3" aria-label="Saved links">
            {data.items.map((l) => (
              <LinkRow key={l.id} link={l} />
            ))}
          </ul>
          {data.totalPages > 1 && (
            <nav aria-label="Pages" className="mt-6 flex items-center justify-between text-sm">
              <Button variant="ghost" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
                <ChevronLeft aria-hidden /> Previous
              </Button>
              <span className="text-muted-foreground">
                Page {data.page + 1} of {data.totalPages}
              </span>
              <Button variant="ghost" disabled={data.last} onClick={() => setPage((p) => p + 1)}>
                Next <ChevronRight aria-hidden />
              </Button>
            </nav>
          )}
        </div>
      )}
    </>
  );
}
