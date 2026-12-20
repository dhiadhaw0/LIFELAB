import type { Metadata } from "next";
import { HabitsPage } from "@/features/grow/components/habits-page";

export const metadata: Metadata = { title: "Habits" };

export default function Page() {
  return <HabitsPage />;
}
