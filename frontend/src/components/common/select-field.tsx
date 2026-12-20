import { forwardRef, useId, type ComponentProps } from "react";
import { Label } from "@/components/ui/label";

type Props = Omit<ComponentProps<"select">, "id"> & { label: string; hideLabel?: boolean };

/** Native <select> (accessible and mobile-friendly) styled to match the inputs. */
export const SelectField = forwardRef<HTMLSelectElement, Props>(function SelectField(
  { label, hideLabel, className, children, ...rest },
  ref,
) {
  const id = useId();
  return (
    <div className="space-y-1.5">
      <Label htmlFor={id} className={hideLabel ? "sr-only" : undefined}>
        {label}
      </Label>
      <select
        id={id}
        ref={ref}
        className={`h-10 w-full rounded-lg border border-input bg-transparent px-2.5 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50 disabled:opacity-50 ${className ?? ""}`}
        {...rest}
      >
        {children}
      </select>
    </div>
  );
});
