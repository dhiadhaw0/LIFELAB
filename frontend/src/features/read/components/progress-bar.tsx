/** A reading progress bar exposed to assistive technology. Renders nothing visual-only: the numbers are in the label. */
export function ProgressBar({ percent, label }: { percent: number | undefined; label: string }) {
  if (percent === undefined) return null;
  const value = Math.max(0, Math.min(100, percent));
  return (
    <div
      role="progressbar"
      aria-label={label}
      aria-valuemin={0}
      aria-valuemax={100}
      aria-valuenow={value}
      aria-valuetext={`${value}%`}
      className="h-2 w-full overflow-hidden rounded-full bg-sand"
    >
      <div className="h-full rounded-full bg-terracotta transition-[width]" style={{ width: `${value}%` }} />
    </div>
  );
}
