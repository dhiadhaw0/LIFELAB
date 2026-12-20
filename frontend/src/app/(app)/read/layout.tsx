import type { ReactNode } from "react";
import { ReadNav } from "@/features/read/components/read-nav";

export default function ReadLayout({ children }: { children: ReactNode }) {
  return (
    <>
      <ReadNav />
      {children}
    </>
  );
}
