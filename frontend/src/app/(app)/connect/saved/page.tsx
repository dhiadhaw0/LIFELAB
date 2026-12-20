import type { Metadata } from "next";
import { SavedPage } from "@/features/connect/components/saved-page";

export const metadata: Metadata = { title: "Saved · Connect" };

export default function Page() {
  return <SavedPage />;
}
