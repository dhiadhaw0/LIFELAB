import type { Metadata } from "next";
import { ModulePlaceholder } from "@/components/common/module-placeholder";
import { NAV_ITEMS } from "@/lib/navigation";

const item = NAV_ITEMS.find((i) => i.href === "/connect")!;
export const metadata: Metadata = { title: item.label };

export default function Page() {
  return (
    <ModulePlaceholder
      item={item}
      phase="Phase 3"
      planned={[
        "Public profiles, followers and following",
        "Likes, comments and bookmarks",
        "A feed and discovery of what others share",
        "Notifications and reporting",
      ]}
    />
  );
}
