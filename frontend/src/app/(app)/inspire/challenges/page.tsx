import type { Metadata } from "next";
import { ChallengesPage } from "@/features/inspire/components/challenges-page";

export const metadata: Metadata = { title: "Challenges" };

export default function Page() {
  return <ChallengesPage />;
}
