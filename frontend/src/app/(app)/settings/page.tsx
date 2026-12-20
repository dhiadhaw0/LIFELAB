import type { Metadata } from "next";
import { PageHeader } from "@/components/common/page-header";
import { SettingsView } from "@/features/settings/components/settings-view";

export const metadata: Metadata = { title: "Settings" };

export default function Page() {
  return (
    <>
      <PageHeader eyebrow="Settings" title="Your profile & account" description="Manage how you appear, and keep your account secure." />
      <SettingsView />
    </>
  );
}
