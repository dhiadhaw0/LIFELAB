import type { ReactNode } from "react";
import { GrowNav } from "@/features/grow/components/grow-nav";

export default function GrowLayout({ children }: { children: ReactNode }) {
  return (
    <>
      <GrowNav />
      {children}
    </>
  );
}
