"use client";

import { PageHeader } from "@/components/common/page-header";
import { useSession } from "../hooks";

export function DashboardGreeting() {
  const { data: user } = useSession();
  const firstName = user?.displayName.trim().split(/\s+/)[0];
  return (
    <PageHeader
      eyebrow={firstName ? `Welcome back, ${firstName}` : "Welcome back"}
      title="What would you like to do today?"
      description="Pick up where you left off, or start something new."
    />
  );
}
