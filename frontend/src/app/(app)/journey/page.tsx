import type { Metadata } from "next";
import { TimelinePage } from "@/features/journey/components/timeline-page";

export const metadata: Metadata = { title: "My Life Journey" };

export default function Page() {
  return <TimelinePage />;
}
