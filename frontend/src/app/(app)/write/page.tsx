import type { Metadata } from "next";
import { ModulePlaceholder } from "@/components/common/module-placeholder";
import { NAV_ITEMS } from "@/lib/navigation";

const item = NAV_ITEMS.find((i) => i.href === "/write")!;
export const metadata: Metadata = { title: item.label };

export default function Page() {
  return (
    <ModulePlaceholder
      item={item}
      phase="Phase 2"
      planned={[
        "A distraction-free rich-text editor",
        "Drafts, private journal entries and public articles",
        "Cover images, categories and tags",
        "Preview and publish, plus your writing history",
      ]}
    />
  );
}
