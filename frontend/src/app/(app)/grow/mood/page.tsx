import type { Metadata } from "next";
import { MoodPage } from "@/features/grow/components/mood-page";

export const metadata: Metadata = { title: "Mood" };

export default function Page() {
  return <MoodPage />;
}
