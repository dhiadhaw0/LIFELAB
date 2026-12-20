"use client";

import Link from "next/link";
import { useSession } from "@/features/auth/hooks";

/** The corner link of a public page: back into the app when signed in, otherwise to the login. */
export function PublicNav() {
  const user = useSession().data;
  return user ? (
    <Link href="/dashboard" className="text-sm font-medium text-terracotta underline-offset-4 hover:underline">
      Open LIFELAB
    </Link>
  ) : (
    <Link href="/login" className="text-sm text-muted-foreground underline-offset-4 hover:underline">
      Log in
    </Link>
  );
}
