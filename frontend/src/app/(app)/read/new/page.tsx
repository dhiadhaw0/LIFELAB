import type { Metadata } from "next";
import { NewBookPage } from "@/features/read/components/new-book-page";

export const metadata: Metadata = { title: "Add a book" };

export default function Page() {
  return <NewBookPage />;
}
