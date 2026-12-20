import type { Metadata } from "next";
import { IdeasPage } from "@/features/inspire/components/ideas-page";

export const metadata: Metadata = { title: "Inspire" };

export default function Page() {
  return <IdeasPage />;
}
