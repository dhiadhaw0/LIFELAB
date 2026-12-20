import type { Metadata } from "next";
import { ListDetail } from "@/features/read/components/list-detail";

export const metadata: Metadata = { title: "Reading list" };

export default async function Page({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  return <ListDetail id={id} />;
}
