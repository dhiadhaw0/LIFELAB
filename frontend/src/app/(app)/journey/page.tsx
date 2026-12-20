import type { Metadata } from "next";
import { ModulePlaceholder } from "@/components/common/module-placeholder";
import { NAV_ITEMS } from "@/lib/navigation";

const item = NAV_ITEMS.find((i) => i.href === "/journey")!;
export const metadata: Metadata = { title: item.label };

export default function Page() {
  return (
    <ModulePlaceholder
      item={item}
      phase="Phase 2"
      planned={[
        "One chronological timeline across every module",
        "Category filters, images and visibility controls",
        "Monthly summaries and yearly recaps",
      ]}
    />
  );
}
