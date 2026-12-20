"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { Flag } from "lucide-react";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { FormAlert } from "@/components/common/form-alert";
import { SelectField } from "@/components/common/select-field";
import { Button } from "@/components/ui/button";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { isApiError } from "@/lib/api/errors";
import { useConnectMutations } from "../hooks";
import { reportSchema, type ReportValues } from "../schemas";
import { REPORT_REASON_LABEL, type ReportReason, type ReportTarget } from "../types";

/** "Report" for an article, experience, comment or profile: a small inline form, then a thank-you. */
export function ReportButton({ targetType, targetId, subject }: { targetType: ReportTarget; targetId: string; subject: string }) {
  const { report } = useConnectMutations();
  const [open, setOpen] = useState(false);
  const [done, setDone] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<ReportValues>({ resolver: zodResolver(reportSchema), defaultValues: { reason: "SPAM", details: "" } });

  if (done) return <p className="text-sm text-muted-foreground">Thank you. An administrator will take a look.</p>;
  if (!open) {
    return (
      <Button type="button" size="sm" variant="ghost" className="text-muted-foreground" onClick={() => setOpen(true)}>
        <Flag aria-hidden /> Report<span className="sr-only"> {subject}</span>
      </Button>
    );
  }

  function onSubmit(v: ReportValues) {
    setError(null);
    report.mutate(
      { targetType, targetId, reason: v.reason as ReportReason, details: v.details || undefined },
      { onSuccess: () => setDone(true), onError: (e) => setError(isApiError(e) ? e.message : "Could not send the report.") },
    );
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} noValidate aria-label={`Report ${subject}`} className="space-y-3 rounded-2xl bg-sand/60 p-4">
      {error && <FormAlert>{error}</FormAlert>}
      <SelectField label="Why are you reporting this?" {...register("reason")}>
        {(Object.keys(REPORT_REASON_LABEL) as ReportReason[]).map((r) => (
          <option key={r} value={r}>
            {REPORT_REASON_LABEL[r]}
          </option>
        ))}
      </SelectField>
      <div className="space-y-1.5">
        <Label htmlFor={`report-details-${targetId}`}>Anything we should know? (optional)</Label>
        <Textarea id={`report-details-${targetId}`} rows={2} aria-invalid={errors.details ? true : undefined} {...register("details")} />
        {errors.details && <p className="text-xs font-medium text-destructive">{errors.details.message}</p>}
      </div>
      <div className="flex gap-2">
        <Button type="submit" size="sm" disabled={report.isPending}>
          {report.isPending ? "Sending…" : "Send report"}
        </Button>
        <Button type="button" size="sm" variant="ghost" onClick={() => setOpen(false)}>
          Cancel
        </Button>
      </div>
    </form>
  );
}
