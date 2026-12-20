import type { Metadata } from "next";
import { CreateHome } from "@/features/create/components/create-home";

export const metadata: Metadata = { title: "Create" };

export default function Page() {
  return <CreateHome />;
}
