import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { Clock } from "lucide-react";
import { Logo } from "@/components/layout/logo";
import { Markdown } from "@/components/common/markdown";
import { UserAvatar } from "@/components/common/user-avatar";
import { PublicEngagement } from "@/features/connect/components/public-engagement";
import { PublicNav } from "@/features/connect/components/public-nav";
import type { Post } from "@/features/write/types";

/**
 * Public reading page for a PUBLISHED article. Rendered on the server with no credentials, so it can
 * only ever show what an anonymous visitor may see: the API answers 404 for everything else.
 */
const BACKEND_URL = process.env.BACKEND_URL ?? "http://localhost:8080";
const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

async function load(id: string): Promise<Post | null> {
  if (!UUID.test(id)) return null; // never forward arbitrary path segments to the API
  const res = await fetch(`${BACKEND_URL}/api/v1/posts/${id}`, { cache: "no-store" });
  if (res.status === 404) return null;
  if (!res.ok) throw new Error(`Could not load the article (${res.status})`);
  return res.json();
}

export async function generateMetadata({ params }: { params: Promise<{ id: string }> }): Promise<Metadata> {
  const post = await load((await params).id);
  if (!post) return { title: "Article not found" };
  return {
    title: post.title || "Untitled",
    description: post.excerpt || undefined,
    authors: [{ name: post.author.displayName }],
    openGraph: { title: post.title, description: post.excerpt, type: "article" },
  };
}

const date = new Intl.DateTimeFormat("en", { day: "numeric", month: "long", year: "numeric", timeZone: "UTC" });

export default async function PublicArticlePage({ params }: { params: Promise<{ id: string }> }) {
  const post = await load((await params).id);
  if (!post) notFound();

  return (
    <div className="min-h-dvh bg-background">
      <header className="mx-auto flex max-w-3xl items-center justify-between px-6 py-6">
        <Link href="/" aria-label="LIFELAB home">
          <Logo />
        </Link>
        <PublicNav />
      </header>
      <main className="mx-auto max-w-3xl px-6 pb-24">
        <article>
          {post.coverUrl && (
            // eslint-disable-next-line @next/next/no-img-element -- same-origin public file served by the API
            <img src={post.coverUrl} alt="" className="mb-10 aspect-[16/8] w-full rounded-3xl object-cover" />
          )}
          {post.category && (
            <p className="mb-3 text-xs font-medium tracking-[0.18em] text-terracotta uppercase">{post.category.name}</p>
          )}
          <h1 className="font-heading text-4xl leading-tight font-semibold sm:text-5xl">{post.title}</h1>
          {post.subtitle && <p className="mt-4 text-xl text-muted-foreground">{post.subtitle}</p>}
          <div className="mt-6 flex flex-wrap items-center gap-x-4 gap-y-2 text-sm text-muted-foreground">
            <span className="flex items-center gap-2">
              <UserAvatar name={post.author.displayName} src={post.author.avatarUrl} size="sm" />
              <span className="font-medium text-foreground">{post.author.displayName}</span>
            </span>
            {post.publishedAt && <time dateTime={post.publishedAt}>{date.format(new Date(post.publishedAt))}</time>}
            <span className="inline-flex items-center gap-1">
              <Clock className="size-3.5" aria-hidden /> {post.readingMinutes} min read
            </span>
          </div>
          <div className="mt-10">
            <Markdown>{post.content}</Markdown>
          </div>
          {post.tags.length > 0 && (
            <ul aria-label="Tags" className="mt-12 flex flex-wrap gap-2">
              {post.tags.map((t) => (
                <li key={t} className="rounded-full bg-sand px-3 py-1 text-xs text-muted-foreground">
                  #{t}
                </li>
              ))}
            </ul>
          )}
        </article>
        <PublicEngagement type="ARTICLE" id={post.id} authorId={post.author.id} subject="this article" />
      </main>
    </div>
  );
}
