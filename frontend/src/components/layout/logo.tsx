import Link from "next/link";

export function Logo({ href = "/dashboard" }: { href?: string }) {
  return (
    <Link href={href} className="inline-flex items-baseline gap-2 rounded-md outline-none focus-visible:ring-3 focus-visible:ring-ring/50">
      <span className="font-heading text-xl font-semibold tracking-tight">LIFELAB</span>
      <span className="size-1.5 rounded-full bg-terracotta" aria-hidden />
    </Link>
  );
}
