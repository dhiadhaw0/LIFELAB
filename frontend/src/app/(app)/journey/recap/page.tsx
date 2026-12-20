import type { Metadata } from "next";
import { RecapPage } from "@/features/journey/components/recap-page";

export const metadata: Metadata = { title: "Recap" };

export default function Page() {
  return <RecapPage />;
}
