import type { Metadata } from "next";
import { ExploreGalleryPage } from "@/features/explore/components/gallery-page";

export const metadata: Metadata = { title: "Explore gallery" };

export default function Page() {
  return <ExploreGalleryPage />;
}
