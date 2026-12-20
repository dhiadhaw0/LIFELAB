import type { Metadata } from "next";
import { ReadHome } from "@/features/read/components/read-home";

export const metadata: Metadata = { title: "Read" };

export default function Page() {
  return <ReadHome />;
}
