import type { Metadata } from "next";
import { GalleryPage } from "@/features/create/components/gallery-page";

export const metadata: Metadata = { title: "Gallery" };

export default function Page() {
  return <GalleryPage />;
}
