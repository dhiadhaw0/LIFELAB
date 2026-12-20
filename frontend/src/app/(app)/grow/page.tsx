import type { Metadata } from "next";
import { GrowHome } from "@/features/grow/components/grow-home";

export const metadata: Metadata = { title: "Grow" };

export default function Page() {
  return <GrowHome />;
}
