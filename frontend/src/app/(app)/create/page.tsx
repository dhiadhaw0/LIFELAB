import type { Metadata } from "next";
import { ModulePlaceholder } from "@/components/common/module-placeholder";
import { NAV_ITEMS } from "@/lib/navigation";

const item = NAV_ITEMS.find((i) => i.href === "/create")!;
export const metadata: Metadata = { title: item.label };

export default function Page() {
  return (
    <ModulePlaceholder
      item={item}
      phase="Phase 2"
      planned={[
        "Projects with materials, tools and budget",
        "Step-by-step documentation with photos",
        "Progress tracking and a visual gallery",
      ]}
    />
  );
}
