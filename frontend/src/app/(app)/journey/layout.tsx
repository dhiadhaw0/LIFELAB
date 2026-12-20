import type { ReactNode } from "react";
import { JourneyNav } from "@/features/journey/components/journey-nav";

export default function JourneyLayout({ children }: { children: ReactNode }) {
  return (
    <>
      <JourneyNav />
      {children}
    </>
  );
}
