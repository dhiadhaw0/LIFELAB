import type { Metadata } from "next";
import { Suspense } from "react";
import { JournalPage } from "@/features/grow/components/journal-page";

export const metadata: Metadata = { title: "Journal" };

export default function Page() {
  return (
    <Suspense>
      <JournalPage />
    </Suspense>
  );
}
