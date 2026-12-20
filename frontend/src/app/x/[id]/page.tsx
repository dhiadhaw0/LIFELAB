import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { Logo } from "@/components/layout/logo";
import { UserAvatar } from "@/components/common/user-avatar";
import { PublicEngagement } from "@/features/connect/components/public-engagement";
import { PublicNav } from "@/features/connect/components/public-nav";
import { ExperienceFacts } from "@/features/explore/components/experience-view";
import type { Experience } from "@/features/explore/types";

/**
 * Public page for a PUBLIC experience. Rendered on the server with no credentials, so it can only ever show what an
 * anonymous visitor may see: the API answers 404 for everything else.
 */
const BACKEND_URL = process.env.BACKEND_URL ?? "http://localhost:8080";
const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

async function load(id: string): Promise<Experience | null> {
  if (!UUID.test(id)) return null; // never forward arbitrary path segments to the API
  const res = await fetch(`${BACKEND_URL}/api/v1/experiences/${id}`, { cache: "no-store" });
  if (res.status === 404) return null;
  if (!res.ok) throw new Error(`Could not load the experience (${res.status})`);
  return res.json();
}

export async function generateMetadata({ params }: { params: Promise<{ id: string }> }): Promise<Metadata> {
  const e = await load((await params).id);
  if (!e) return { title: "Experience not found" };
  const description = e.description?.slice(0, 160) ?? e.location;
  return {
    title: e.title,
    description,
    authors: e.author ? [{ name: e.author.displayName }] : undefined,
    openGraph: { title: e.title, description },
  };
}

export default async function PublicExperiencePage({ params }: { params: Promise<{ id: string }> }) {
  const e = await load((await params).id);
  if (!e) notFound();

  return (
    <div className="min-h-dvh bg-background">
      <header className="mx-auto flex max-w-3xl items-center justify-between px-6 py-6">
        <Link href="/" aria-label="LIFELAB home">
          <Logo />
        </Link>
        <PublicNav />
      </header>
      <main className="mx-auto max-w-3xl px-6 pb-24">
        <article className="space-y-8">
          {e.coverUrl && (
            // eslint-disable-next-line @next/next/no-img-element -- same-origin public file served by the API
            <img src={e.coverUrl} alt={`Cover of ${e.title}`} className="aspect-[16/8] w-full rounded-3xl object-cover" />
          )}
          <ExperienceFacts experience={e} />
          {e.author && (
            <p className="flex items-center gap-2 text-sm text-muted-foreground">
              <UserAvatar name={e.author.displayName} src={e.author.avatarUrl} size="sm" />
              Shared by <span className="font-medium text-foreground">{e.author.displayName}</span>
            </p>
          )}
          {e.images.length > 0 && (
            <section aria-label="Photos" className="space-y-4">
              <h2 className="font-heading text-2xl font-semibold">Photos</h2>
              <ul className="grid gap-4 sm:grid-cols-2">
                {e.images.map((p) => (
                  <li key={p.id} className="space-y-1.5">
                    {/* eslint-disable-next-line @next/next/no-img-element -- same-origin public file served by the API */}
                    <img src={p.url} alt={p.caption ?? `Photo of ${e.title}`} className="aspect-[4/3] w-full rounded-2xl object-cover" />
                    {p.caption && <p className="text-sm text-muted-foreground">{p.caption}</p>}
                  </li>
                ))}
              </ul>
            </section>
          )}
        </article>
        <PublicEngagement type="EXPERIENCE" id={e.id} authorId={e.author?.id} subject="this experience" />
      </main>
    </div>
  );
}
