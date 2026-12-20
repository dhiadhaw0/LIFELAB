import type { Metadata } from "next";
import { ModulePlaceholder } from "@/components/common/module-placeholder";
import { NAV_ITEMS } from "@/lib/navigation";

const item = NAV_ITEMS.find((i) => i.href === "/explore")!;
export const metadata: Metadata = { title: item.label };

export default function Page() {
  return (
    <ModulePlaceholder
      item={item}
      phase="Phase 2"
      planned={[
        "Travel journal and places visited",
        "Photo galleries and trip planning",
        "Experiences wishlist and favourite destinations",
      ]}
    />
  );
}
