import type { Metadata } from "next";
import { ExperienceDetail } from "@/features/explore/components/experience-detail";

export const metadata: Metadata = { title: "Experience" };

export default async function Page({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  return <ExperienceDetail id={id} />;
}
