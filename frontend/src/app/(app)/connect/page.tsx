import type { Metadata } from "next";
import { FeedPage } from "@/features/connect/components/feed-page";

export const metadata: Metadata = { title: "Connect" };

export default function Page() {
  return <FeedPage />;
}
