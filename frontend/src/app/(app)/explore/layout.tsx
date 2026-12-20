import type { ReactNode } from "react";
import { ExploreNav } from "@/features/explore/components/explore-nav";

export default function ExploreLayout({ children }: { children: ReactNode }) {
  return (
    <>
      <ExploreNav />
      {children}
    </>
  );
}
