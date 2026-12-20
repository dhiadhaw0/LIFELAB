import type { Metadata } from "next";
import { ModulePlaceholder } from "@/components/common/module-placeholder";
import { NAV_ITEMS } from "@/lib/navigation";

const item = NAV_ITEMS.find((i) => i.href === "/read")!;
export const metadata: Metadata = { title: item.label };

export default function Page() {
  return (
    <ModulePlaceholder
      item={item}
      phase="Phase 2"
      planned={[
        "Add books and save external articles",
        "Track progress: planned, reading, completed",
        "Quotations, notes, reviews and ratings",
        "Reading lists and a reading dashboard",
      ]}
    />
  );
}
