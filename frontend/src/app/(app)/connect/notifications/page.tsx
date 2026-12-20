import type { Metadata } from "next";
import { NotificationsPage } from "@/features/connect/components/notifications-page";

export const metadata: Metadata = { title: "Notifications · Connect" };

export default function Page() {
  return <NotificationsPage />;
}
