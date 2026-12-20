import type { Metadata } from "next";
import { NewExperiencePage } from "@/features/explore/components/new-experience-page";

export const metadata: Metadata = { title: "New experience" };

export default function Page() {
  return <NewExperiencePage />;
}
