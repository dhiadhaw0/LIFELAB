"use client";

import { Lightbulb, Plus } from "lucide-react";
import { useState } from "react";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { PageHeader } from "@/components/common/page-header";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Skeleton } from "@/components/ui/skeleton";
import { Pager } from "@/features/connect/components/pager";
import { useIdeas } from "../hooks";
import { AREAS, AREA_LABEL, IDEA_STATUSES, IDEA_STATUS_LABEL, type IdeaArea, type IdeaStatus } from "../types";
import { IdeaCard } from "./idea-card";
import { IdeaForm } from "./idea-form";

const PAGE_SIZE = 12;

export function IdeasPage() {
  const [status, setStatus] = useState<IdeaStatus | "">("");
  const [area, setArea] = useState<IdeaArea | "">("");
  const [q, setQ] = useState("");
  const [page, setPage] = useState(0);
  const [adding, setAdding] = useState(false);
  const filtered = status !== "" || area !== "" || q.trim() !== "";
  const ideas = useIdeas({ status: status || undefined, area: area || undefined, q: q.trim() || undefined, page, size: PAGE_SIZE });
  const data = ideas.data;

  return (
    <>
      <PageHeader
        eyebrow="Inspire"
        title="Idea box"
        description="A place to put the thoughts that arrive at odd moments. Nothing here is public, and nothing has to become anything."
        action={
          !adding && (
            <Button type="button" onClick={() => setAdding(true)}>
              <Plus aria-hidden /> New idea
            </Button>
          )
        }
      />

      {adding && (
        <section aria-label="New idea" className="mb-8 rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
          <h2 className="mb-4 font-heading text-xl font-semibold">New idea</h2>
          <IdeaForm onSaved={() => setAdding(false)} onCancel={() => setAdding(false)} />
        </section>
      )}

      <div className="mb-6 flex flex-wrap items-end gap-3" role="search" aria-label="Filter ideas">
        <div className="min-w-48 flex-1">
          <label htmlFor="idea-filter-q" className="sr-only">
            Search your ideas
          </label>
          <Input
            id="idea-filter-q"
            type="search"
            placeholder="Search your ideas"
            value={q}
            maxLength={100}
            onChange={(e) => {
              setQ(e.target.value);
              setPage(0);
            }}
            className="h-10"
          />
        </div>
        <label className="sr-only" htmlFor="idea-filter-status">
          Status
        </label>
        <select
          id="idea-filter-status"
          value={status}
          onChange={(e) => {
            setStatus(e.target.value as IdeaStatus | "");
            setPage(0);
          }}
          className="h-10 rounded-lg border border-input bg-transparent px-2.5 text-sm"
        >
          <option value="">Any status</option>
          {IDEA_STATUSES.map((s) => (
            <option key={s} value={s}>
              {IDEA_STATUS_LABEL[s]}
            </option>
          ))}
        </select>
        <label className="sr-only" htmlFor="idea-filter-area">
          Area
        </label>
        <select
          id="idea-filter-area"
          value={area}
          onChange={(e) => {
            setArea(e.target.value as IdeaArea | "");
            setPage(0);
          }}
          className="h-10 rounded-lg border border-input bg-transparent px-2.5 text-sm"
        >
          <option value="">Any area</option>
          {AREAS.map((a) => (
            <option key={a} value={a}>
              {AREA_LABEL[a]}
            </option>
          ))}
        </select>
      </div>

      {!data ? (
        ideas.isError ? (
          <FormAlert>Could not load your ideas. Please try again.</FormAlert>
        ) : (
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3" aria-busy="true" aria-label="Loading your ideas">
            <Skeleton className="h-40 rounded-3xl" />
            <Skeleton className="h-40 rounded-3xl" />
            <Skeleton className="hidden h-40 rounded-3xl lg:block" />
          </div>
        )
      ) : data.items.length === 0 ? (
        <EmptyState
          icon={<Lightbulb />}
          title={filtered ? "No idea matches" : "The box is empty"}
          description={filtered ? "Try another word or clear a filter." : "Write down the next thing you would like to try. It can be half a thought."}
        />
      ) : (
        <div className={ideas.isPlaceholderData ? "opacity-60 transition-opacity" : "transition-opacity"}>
          <ul className="grid items-start gap-4 sm:grid-cols-2 lg:grid-cols-3" aria-label="Ideas">
            {data.items.map((i) => (
              <IdeaCard key={i.id} idea={i} />
            ))}
          </ul>
          <Pager page={page} totalPages={data.totalPages} onPage={setPage} label="Idea pages" />
        </div>
      )}
    </>
  );
}
