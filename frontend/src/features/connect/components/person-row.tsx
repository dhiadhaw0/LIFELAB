"use client";

import Link from "next/link";
import { UserAvatar } from "@/components/common/user-avatar";
import { profileHref, type Person } from "../types";
import { FollowButton } from "./follow-button";

export function PersonRow({ person }: { person: Person }) {
  return (
    <li className="flex items-center gap-4 rounded-3xl bg-card p-4 shadow-soft ring-1 ring-border">
      <UserAvatar name={person.displayName} src={person.avatarUrl} />
      <div className="min-w-0 flex-1">
        <Link href={profileHref(person.id)} className="block truncate font-medium hover:text-terracotta">
          {person.displayName}
          {person.me && <span className="ml-2 text-xs font-normal text-muted-foreground">(you)</span>}
        </Link>
        {person.bio && <p dir="auto" className="line-clamp-1 text-sm text-muted-foreground">{person.bio}</p>}
      </div>
      {!person.me && <FollowButton userId={person.id} name={person.displayName} following={person.following} />}
    </li>
  );
}

export function PeopleList({ people }: { people: Person[] }) {
  return <ul className="space-y-3">{people.map((p) => <PersonRow key={p.id} person={p} />)}</ul>;
}
