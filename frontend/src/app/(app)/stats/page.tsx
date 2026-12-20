import type { Metadata } from "next";
import { StatsPage } from "@/features/stats/components/stats-page";

export const metadata: Metadata = { title: "Statistics" };

export default function Page() {
  return <StatsPage />;
}
