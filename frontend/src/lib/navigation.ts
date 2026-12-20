import {
  Compass,
  Hammer,
  Lightbulb,
  BookOpen,
  LayoutDashboard,
  PenLine,
  Route,
  Search,
  ChartColumn,
  Settings,
  Sparkles,
  Sprout,
  Users,
  type LucideIcon,
} from "lucide-react";

export type NavItem = {
  href: string;
  label: string;
  icon: LucideIcon;
  /** One-line purpose, reused by the dashboard shortcuts and placeholder pages. */
  blurb: string;
};

/** Single source of truth for sidebar, mobile navigation and dashboard shortcuts. */
export const NAV_ITEMS: NavItem[] = [
  { href: "/dashboard", label: "Dashboard", icon: LayoutDashboard, blurb: "Your day at a glance." },
  { href: "/write", label: "Write", icon: PenLine, blurb: "Articles, posts and private journal entries." },
  { href: "/read", label: "Read", icon: BookOpen, blurb: "Your library, notes and quotations." },
  { href: "/create", label: "Create", icon: Hammer, blurb: "Hands-on projects, step by step." },
  { href: "/explore", label: "Explore", icon: Compass, blurb: "Trips, places and experiences." },
  { href: "/grow", label: "Grow", icon: Sprout, blurb: "Goals, habits and reflections." },
  { href: "/inspire", label: "Inspire", icon: Lightbulb, blurb: "Ideas to keep and small challenges to try." },
  { href: "/assistant", label: "Assistant", icon: Sparkles, blurb: "Optional suggestions on text you choose to send." },
  { href: "/connect", label: "Connect", icon: Users, blurb: "People, sharing and discovery." },
  { href: "/journey", label: "My Life Journey", icon: Route, blurb: "Your timeline across everything." },
  { href: "/search", label: "Search", icon: Search, blurb: "Find anything you have written, read or planned." },
  { href: "/stats", label: "Statistics", icon: ChartColumn, blurb: "Your numbers across LIFELAB." },
  { href: "/settings", label: "Settings", icon: Settings, blurb: "Profile, privacy and account." },
];

export const PRIMARY_MOBILE_HREFS = ["/dashboard", "/write", "/read", "/create"];

export function isActive(pathname: string, href: string) {
  return pathname === href || pathname.startsWith(`${href}/`);
}
