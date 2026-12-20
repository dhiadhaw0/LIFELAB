import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { Logo } from "@/components/layout/logo";
import { ProfileView } from "@/features/connect/components/profile-view";
import { PublicNav } from "@/features/connect/components/public-nav";
import type { Profile } from "@/features/connect/types";

/**
 * Public profile page. The server only checks that the profile is public (a private one is a 404, exactly like one that
 * does not exist); everything that depends on who is looking, such as following, is filled in by the browser.
 */
const BACKEND_URL = process.env.BACKEND_URL ?? "http://localhost:8080";
const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

async function load(id: string): Promise<Profile | null> {
  if (!UUID.test(id)) return null; // never forward arbitrary path segments to the API
  const res = await fetch(`${BACKEND_URL}/api/v1/profiles/${id}`, { cache: "no-store" });
  if (res.status === 404) return null;
  if (!res.ok) throw new Error(`Could not load the profile (${res.status})`);
  return res.json();
}

export async function generateMetadata({ params }: { params: Promise<{ id: string }> }): Promise<Metadata> {
  const p = await load((await params).id);
  if (!p) return { title: "Profile not found" };
  return { title: p.displayName, description: p.bio?.slice(0, 160) };
}

export default async function PublicProfilePage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const profile = await load(id);
  if (!profile) notFound();

  return (
    <div className="min-h-dvh bg-background">
      <header className="mx-auto flex max-w-3xl items-center justify-between px-6 py-6">
        <Link href="/" aria-label="LIFELAB home">
          <Logo />
        </Link>
        <PublicNav />
      </header>
      <main id="main" className="mx-auto max-w-3xl px-6 pb-24">
        <ProfileView id={profile.id} />
      </main>
    </div>
  );
}
