"use client";

import { LogOut } from "lucide-react";
import { Avatar, AvatarFallback } from "@/components/ui/avatar";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { useLogout, useSession } from "../hooks";

export function UserMenu() {
  const { data: user } = useSession();
  const logout = useLogout();

  if (!user) return <Skeleton className="h-12 w-full rounded-xl" />;

  return (
    <div className="flex items-center gap-3 px-2">
      <Avatar>
        <AvatarFallback className="bg-sand font-medium text-terracotta">
          {user.displayName.trim().charAt(0).toUpperCase()}
        </AvatarFallback>
      </Avatar>
      <div className="min-w-0 flex-1">
        <p className="truncate text-sm font-medium">{user.displayName}</p>
        <p className="truncate text-xs text-muted-foreground">{user.email}</p>
      </div>
      <Button
        variant="ghost"
        size="icon"
        aria-label="Log out"
        title="Log out"
        disabled={logout.isPending}
        onClick={() => logout.mutate()}
      >
        <LogOut aria-hidden />
      </Button>
    </div>
  );
}
