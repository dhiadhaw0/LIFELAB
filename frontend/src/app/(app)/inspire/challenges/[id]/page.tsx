import type { Metadata } from "next";
import { ChallengeDetail } from "@/features/inspire/components/challenge-detail";

export const metadata: Metadata = { title: "Challenge" };

export default async function Page({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  return <ChallengeDetail id={id} />;
}
