"use client";

import { Check, Copy, ShieldCheck, Sparkles } from "lucide-react";
import { useState } from "react";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { PageHeader } from "@/components/common/page-header";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { Textarea } from "@/components/ui/textarea";
import { isApiError } from "@/lib/api/errors";
import { cn } from "@/lib/utils";
import { useAssistantStatus, useSuggest } from "../hooks";
import { TASK_INFO, canSend, type AssistantStatus, type AssistantTask, type Suggestion } from "../types";

function messageFor(error: unknown): string {
  if (isApiError(error)) {
    if (error.status === 429) return "You have used today's allowance. It starts again at midnight (UTC).";
    if (error.status === 503) return "The assistant is not available right now.";
    if (error.status === 502) return `${error.message}`;
    return error.message;
  }
  return "Something went wrong. Please try again.";
}

function Reply({ suggestion }: { suggestion: Suggestion }) {
  const [copied, setCopied] = useState(false);
  return (
    <section aria-label="Suggestions" className="mt-8 rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
      <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
        <h2 className="font-heading text-xl font-semibold">{TASK_INFO[suggestion.task].label}</h2>
        <Button
          type="button"
          variant="ghost"
          size="sm"
          onClick={() => {
            void navigator.clipboard?.writeText(suggestion.reply).then(() => setCopied(true));
          }}
        >
          {copied ? <Check aria-hidden /> : <Copy aria-hidden />} {copied ? "Copied" : "Copy"}
        </Button>
      </div>
      {/* Always rendered as text, never as HTML. */}
      <div className="text-sm leading-relaxed whitespace-pre-wrap">{suggestion.reply}</div>
      <p className="mt-4 text-xs text-muted-foreground">Suggestions, not answers. This is not saved anywhere: copy what you want to keep.</p>
    </section>
  );
}

function Form({ status }: { status: AssistantStatus }) {
  const suggest = useSuggest();
  const [task, setTask] = useState<AssistantTask>("IMPROVE_WRITING");
  const [text, setText] = useState("");
  const [consent, setConsent] = useState(false);
  const remaining = status.dailyLimit - status.usedToday;
  const verdict = canSend({ text, consent, maxInputChars: status.maxInputChars, remaining });
  const length = text.trim().length;
  const over = length > status.maxInputChars;
  const reply = suggest.data;

  return (
    <>
      <form
        className="space-y-6"
        onSubmit={(e) => {
          e.preventDefault();
          if (!verdict.ok) return;
          suggest.mutate({ task, text: text.trim(), consent }, { onSuccess: () => setConsent(false) });
        }}
      >
        <fieldset className="space-y-2">
          <legend className="mb-2 text-sm font-medium">What would you like?</legend>
          <div className="grid gap-3 sm:grid-cols-2">
            {status.tasks.map((t) => (
              <label
                key={t}
                className={cn(
                  "flex cursor-pointer gap-3 rounded-2xl p-4 ring-1 transition focus-within:ring-2 focus-within:ring-ring",
                  task === t ? "bg-terracotta/10 ring-terracotta/50" : "bg-card ring-border hover:ring-terracotta/30",
                )}
              >
                <input type="radio" name="task" value={t} checked={task === t} onChange={() => setTask(t)} className="mt-1 size-4 accent-[var(--color-terracotta)]" />
                <span>
                  <span className="block text-sm font-medium">{TASK_INFO[t].label}</span>
                  <span className="block text-xs text-muted-foreground">{TASK_INFO[t].hint}</span>
                </span>
              </label>
            ))}
          </div>
        </fieldset>

        <div className="space-y-1.5">
          <label htmlFor="assistant-text" className="text-sm font-medium">
            Your text
          </label>
          <Textarea
            id="assistant-text"
            rows={8}
            value={text}
            placeholder={TASK_INFO[task].placeholder}
            aria-invalid={over ? true : undefined}
            aria-describedby="assistant-count"
            onChange={(e) => setText(e.target.value)}
          />
          <p id="assistant-count" className={cn("text-xs", over ? "font-medium text-destructive" : "text-muted-foreground")}>
            {length.toLocaleString("en")} of {status.maxInputChars.toLocaleString("en")} characters
          </p>
        </div>

        <div className="flex items-start gap-3 rounded-2xl bg-sand/60 p-4">
          <input
            id="assistant-consent"
            type="checkbox"
            checked={consent}
            aria-describedby="assistant-consent-hint"
            onChange={(e) => setConsent(e.target.checked)}
            className="mt-1 size-4 accent-[var(--color-terracotta)]"
          />
          <div>
            <label htmlFor="assistant-consent" className="block text-sm font-medium">
              I agree to send this text to {status.provider}
            </label>
            <p id="assistant-consent-hint" className="text-xs text-muted-foreground">
              Only the text above is sent, nothing else from your account. LIFELAB does not keep it or the reply. {status.provider} handles it under its own terms. You will be asked
              again next time.
            </p>
          </div>
        </div>

        {suggest.isError && <FormAlert>{messageFor(suggest.error)}</FormAlert>}

        <div className="flex flex-wrap items-center gap-4">
          <Button type="submit" disabled={!verdict.ok || suggest.isPending}>
            <Sparkles aria-hidden /> {suggest.isPending ? "Thinking…" : "Get suggestions"}
          </Button>
          <p className="text-xs text-muted-foreground" aria-live="polite">
            {!verdict.ok && length > 0 ? `${verdict.reason} ` : ""}
            {remaining} of {status.dailyLimit} suggestions left today
          </p>
        </div>
      </form>
      {reply && <Reply key={reply.reply} suggestion={reply} />}
    </>
  );
}

export function AssistantPage() {
  const status = useAssistantStatus();
  const data = status.data;

  return (
    <>
      <PageHeader
        eyebrow="Assistant"
        title="A second pair of eyes"
        description="Optional. Ask for suggestions on something you wrote or an idea you had. It only ever sees the text you send, and only when you say so."
      />
      {!data ? (
        status.isError ? (
          <FormAlert>Could not check the assistant. Please try again.</FormAlert>
        ) : (
          <Skeleton className="h-64 rounded-3xl" aria-busy="true" aria-label="Loading the assistant" />
        )
      ) : !data.available ? (
        <EmptyState
          icon={<ShieldCheck />}
          title="The assistant is switched off"
          description="It is optional and off unless whoever runs this LIFELAB turns it on. Everything else works without it, and nothing of yours is sent anywhere."
        />
      ) : (
        <Form status={data} />
      )}
    </>
  );
}
