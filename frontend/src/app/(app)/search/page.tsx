import type { Metadata } from "next";
import { Suspense } from "react";
import { SearchPage } from "@/features/search/components/search-page";

export const metadata: Metadata = { title: "Search" };

export default function Page() {
  // useSearchParams needs a Suspense boundary.
  return (
    <Suspense>
      <SearchPage />
    </Suspense>
  );
}
