import type { ReactNode } from "react";
import { CreateNav } from "@/features/create/components/create-nav";

export default function CreateLayout({ children }: { children: ReactNode }) {
  return (
    <>
      <CreateNav />
      {children}
    </>
  );
}
