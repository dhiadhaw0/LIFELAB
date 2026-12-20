import type { Metadata } from "next";
import { PeoplePage } from "@/features/connect/components/people-page";

export const metadata: Metadata = { title: "People · Connect" };

export default function Page() {
  return <PeoplePage />;
}
