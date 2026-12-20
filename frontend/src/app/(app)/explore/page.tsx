import type { Metadata } from "next";
import { ExploreHome } from "@/features/explore/components/explore-home";

export const metadata: Metadata = { title: "Explore" };

export default function Page() {
  return <ExploreHome />;
}
