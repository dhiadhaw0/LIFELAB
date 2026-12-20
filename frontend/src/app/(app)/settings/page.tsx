import type { Metadata } from "next";
import { ModulePlaceholder } from "@/components/common/module-placeholder";
import { NAV_ITEMS } from "@/lib/navigation";

const item = NAV_ITEMS.find((i) => i.href === "/settings")!;
export const metadata: Metadata = { title: item.label };

export default function Page() {
  return (
    <ModulePlaceholder
      item={item}
      phase="Phase 1b / 2"
      planned={[
        "Profile and avatar",
        "Privacy defaults",
        "Account, password and data controls",
      ]}
    />
  );
}
