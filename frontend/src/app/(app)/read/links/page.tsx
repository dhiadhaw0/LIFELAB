import type { Metadata } from "next";
import { LinksPage } from "@/features/read/components/links-page";

export const metadata: Metadata = { title: "Saved links" };

export default function Page() {
  return <LinksPage />;
}
