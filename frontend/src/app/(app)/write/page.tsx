import type { Metadata } from "next";
import { WriteHome } from "@/features/write/components/write-home";

export const metadata: Metadata = { title: "Write" };

export default function Page() {
  return <WriteHome />;
}
