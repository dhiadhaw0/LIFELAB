import type { Metadata } from "next";
import { NewProjectPage } from "@/features/create/components/new-project-page";

export const metadata: Metadata = { title: "New project" };

export default function Page() {
  return <NewProjectPage />;
}
