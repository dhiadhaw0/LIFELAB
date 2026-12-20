import type { ReactNode } from "react";
import { ConnectNav } from "@/features/connect/components/connect-nav";

export default function ConnectLayout({ children }: { children: ReactNode }) {
  return (
    <>
      <ConnectNav />
      {children}
    </>
  );
}
