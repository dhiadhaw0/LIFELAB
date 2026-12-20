import { Hammer } from "lucide-react";
import { cn } from "@/lib/utils";

/** A project cover, or a quiet placeholder so a workshop without photos still looks intentional. */
export function ProjectCover({ url, title, className = "" }: { url?: string; title: string; className?: string }) {
  if (url) {
    return (
      // eslint-disable-next-line @next/next/no-img-element -- same-origin, access-controlled file; next/image would bypass the API proxy
      <img src={url} alt={`Cover of ${title}`} className={cn("aspect-[4/3] w-full rounded-2xl object-cover", className)} />
    );
  }
  return (
    <div aria-hidden className={cn("grid aspect-[4/3] w-full place-items-center rounded-2xl bg-sand text-terracotta/70", className)}>
      <Hammer className="size-1/5" />
    </div>
  );
}
