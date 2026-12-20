"use client";

import { Search, Users } from "lucide-react";
import Link from "next/link";
import { useEffect, useState } from "react";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { PageHeader } from "@/components/common/page-header";
import { buttonVariants } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Skeleton } from "@/components/ui/skeleton";
import { useSession } from "@/features/auth/hooks";
import { cn } from "@/lib/utils";
import { usePeople } from "../hooks";
import { Pager } from "./pager";
import { PeopleList } from "./person-row";

export function PeoplePage() {
  const [text, setText] = useState("");
  const [q, setQ] = useState("");
  const [page, setPage] = useState(0);
  const people = usePeople(q, page);
  const user = useSession().data;
  const data = people.data;

  // Search as the person types, but not on every keystroke.
  useEffect(() => {
    const t = setTimeout(() => {
      setQ(text.trim());
      setPage(0);
    }, 250);
    return () => clearTimeout(t);
  }, [text]);

  return (
    <>
      <PageHeader
        eyebrow="Connect"
        title="People"
        description="Members who chose to have a public profile. Follow someone to see what they share in your feed."
      />
      {user && !user.publicProfile && (
        <div className="mb-6 flex flex-wrap items-center justify-between gap-3 rounded-2xl bg-sand/70 px-4 py-3 text-sm">
          <p>Your own profile is private, so nobody can find or follow you.</p>
          <Link href="/settings" className="font-medium text-terracotta underline-offset-4 hover:underline">
            Change in Settings
          </Link>
        </div>
      )}
      <div className="relative mb-6 max-w-md space-y-1.5">
        <Label htmlFor="people-search">Search by name</Label>
        <Search className="pointer-events-none absolute top-[2.35rem] left-3 size-4 text-muted-foreground" aria-hidden />
        <Input id="people-search" type="search" value={text} onChange={(e) => setText(e.target.value)} className="h-10 pl-9" placeholder="Ada…" />
      </div>
      {!data ? (
        people.isError ? (
        <FormAlert>Could not load people.</FormAlert>
        ) : (
        <Skeleton className="h-40 rounded-3xl" />
        )
      ) : data.items.length === 0 ? (
        <EmptyState
          icon={<Users />}
          title={q ? "Nobody by that name" : "No public profiles yet"}
          description={q ? "Try another spelling, or a shorter part of the name." : "When members make their profile public, they will appear here."}
          action={
            q ? (
              <button type="button" onClick={() => setText("")} className={cn(buttonVariants({ variant: "secondary" }), "mt-1 h-9 px-4")}>
                Clear search
              </button>
            ) : undefined
          }
        />
      ) : (
        <>
          <PeopleList people={data.items} />
          <Pager page={page} totalPages={data.totalPages} onPage={setPage} label="People pages" />
        </>
      )}
    </>
  );
}
