import { BookOpen } from "lucide-react";

/** A cover image, or a quiet placeholder so a library without covers still looks intentional. */
export function BookCover({ url, title, className = "" }: { url?: string; title: string; className?: string }) {
  if (url) {
    return (
      // eslint-disable-next-line @next/next/no-img-element -- same-origin, access-controlled file; next/image would bypass the API proxy
      <img src={url} alt={`Cover of ${title}`} className={`aspect-[2/3] rounded-lg object-cover shadow-soft ${className}`} />
    );
  }
  return (
    <div
      aria-hidden
      className={`grid aspect-[2/3] place-items-center rounded-lg bg-sand text-terracotta/70 ring-1 ring-border ${className}`}
    >
      <BookOpen className="size-1/3" />
    </div>
  );
}
