import type { Metadata } from "next";
import { ListsPage } from "@/features/read/components/lists-page";

export const metadata: Metadata = { title: "Reading lists" };

export default function Page() {
  return <ListsPage />;
}
