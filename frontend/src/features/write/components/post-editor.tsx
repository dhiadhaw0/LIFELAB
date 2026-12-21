"use client";

import { useQueryClient } from "@tanstack/react-query";
import { ArrowLeft, Eye, Globe, GlobeLock, PencilLine, SlidersHorizontal } from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useCallback, useEffect, useRef, useState, type KeyboardEvent } from "react";
import { ConfirmButton } from "@/components/common/confirm-button";
import { FormAlert } from "@/components/common/form-alert";
import { Markdown } from "@/components/common/markdown";
import { SelectField } from "@/components/common/select-field";
import { Button } from "@/components/ui/button";
import { Textarea } from "@/components/ui/textarea";
import { isApiError } from "@/lib/api/errors";
import { fileIdFromUrl, writeApi } from "../api";
import { draftFrom, sameDraft } from "../draft";
import { useCategories, useDeletePost, useMyTags, usePublishing, postKey, postsKey } from "../hooks";
import { applyFormat, type FormatAction } from "../markdown-format";
import { STATUS_LABEL, type Post, type PostDraft, type PostStatus } from "../types";
import { useAutosave } from "../use-autosave";
import { CoverPicker } from "./cover-picker";
import { EditorToolbar } from "./editor-toolbar";
import { SaveIndicator } from "./save-indicator";
import { KindBadge, StatusBadge } from "./status-badge";
import { TagInput } from "./tag-input";

export function PostEditor({ post }: { post: Post }) {
  const router = useRouter();
  const qc = useQueryClient();
  const categories = useCategories();
  const myTags = useMyTags();
  const { publish, unpublish } = usePublishing();
  const remove = useDeletePost();

  const [draft, setDraft] = useState<PostDraft>(() => draftFrom(post));
  const [coverUrl, setCoverUrl] = useState(post.coverUrl);
  const [status, setStatus] = useState<PostStatus>(post.status);
  const [mode, setMode] = useState<"write" | "preview">("write");
  const [detailsOpen, setDetailsOpen] = useState(false);
  const [confirmPublish, setConfirmPublish] = useState(false);
  const [notice, setNotice] = useState<{ tone: "error" | "success"; text: string } | null>(null);
  const [leaveWarning, setLeaveWarning] = useState(false);

  const versionRef = useRef(post.version);
  const statusRef = useRef(post.status);
  const textarea = useRef<HTMLTextAreaElement>(null);

  const published = status === "PUBLISHED";
  const working = publish.isPending || unpublish.isPending || remove.isPending;

  const save = useCallback(
    async (snapshot: PostDraft) => {
      const saved = await writeApi.update(post.id, snapshot, versionRef.current, statusRef.current === "PUBLISHED");
      versionRef.current = saved.version;
      qc.setQueryData(postKey(post.id), saved);
      qc.invalidateQueries({ queryKey: postsKey });
    },
    [post.id, qc],
  );

  const { state, flush, markSaved } = useAutosave({ value: draft, save, equals: sameDraft });

  // Warn before closing the tab with unsaved work.
  useEffect(() => {
    if (state === "saved") return;
    const handler = (e: BeforeUnloadEvent) => e.preventDefault();
    window.addEventListener("beforeunload", handler);
    return () => window.removeEventListener("beforeunload", handler);
  }, [state]);

  const change = (patch: Partial<PostDraft>) => setDraft((d) => ({ ...d, ...patch }));

  function format(action: FormatAction) {
    const el = textarea.current;
    if (!el) return;
    const r = applyFormat(el.value, el.selectionStart, el.selectionEnd, action);
    change({ content: r.text });
    requestAnimationFrame(() => {
      el.focus();
      el.setSelectionRange(r.selectionStart, r.selectionEnd);
    });
  }

  function onKeyDown(e: KeyboardEvent<HTMLTextAreaElement>) {
    if (!(e.ctrlKey || e.metaKey)) return;
    const map: Record<string, FormatAction> = { b: "bold", i: "italic", k: "link" };
    const key = e.key.toLowerCase();
    if (key === "s") {
      e.preventDefault();
      void flush();
    } else if (map[key]) {
      e.preventDefault();
      format(map[key]);
    }
  }

  async function leave() {
    if (await flush()) router.push("/write");
    else setLeaveWarning(true);
  }

  async function doPublish() {
    setNotice(null);
    if (!(await flush())) {
      setNotice({ tone: "error", text: "Your latest changes could not be saved, so the article was not published." });
      return;
    }
    publish.mutate(post.id, {
      onSuccess: (p) => {
        versionRef.current = p.version;
        statusRef.current = p.status;
        setStatus(p.status);
        setConfirmPublish(false);
        setNotice({ tone: "success", text: "Your article is live." });
      },
      onError: (e) => setNotice({ tone: "error", text: isApiError(e) ? e.message : "Could not publish." }),
    });
  }

  async function doUnpublish() {
    setNotice(null);
    if (!(await flush())) {
      setNotice({ tone: "error", text: "Your latest changes could not be saved. Try again in a moment." });
      return;
    }
    unpublish.mutate(post.id, {
      onSuccess: (p) => {
        versionRef.current = p.version;
        statusRef.current = p.status;
        setStatus(p.status);
        const next: PostDraft = { ...draft, status: "PRIVATE" };
        setDraft(next);
        markSaved(next); // the server already holds this
        setNotice({ tone: "success", text: "Your article is no longer public. It is now private." });
      },
      onError: (e) => setNotice({ tone: "error", text: isApiError(e) ? e.message : "Could not unpublish." }),
    });
  }

  const wordCount = draft.content.trim() ? draft.content.trim().split(/\s+/).length : 0;
  const isArticle = post.kind === "ARTICLE";

  return (
    <div className="mx-auto max-w-3xl pb-24">
      <div className="sticky top-0 z-10 -mx-4 mb-8 flex flex-wrap items-center gap-x-4 gap-y-2 border-b border-border/60 bg-background/90 px-4 py-3 backdrop-blur">
        <Button type="button" variant="ghost" size="sm" onClick={leave}>
          <ArrowLeft aria-hidden /> All writing
        </Button>
        <div className="flex items-center gap-2">
          <KindBadge kind={post.kind} />
          <StatusBadge status={status} />
        </div>
        <div className="ml-auto flex flex-wrap items-center gap-2">
          <SaveIndicator state={state} />
          {state === "conflict" && (
            <Button type="button" size="sm" variant="secondary" onClick={() => window.location.reload()}>
              Reload
            </Button>
          )}
          <Button
            type="button"
            size="sm"
            variant="ghost"
            aria-pressed={mode === "preview"}
            onClick={() => setMode(mode === "write" ? "preview" : "write")}
          >
            {mode === "write" ? <Eye aria-hidden /> : <PencilLine aria-hidden />}
            {mode === "write" ? "Preview" : "Edit"}
          </Button>
          <Button type="button" size="sm" variant="ghost" aria-expanded={detailsOpen} onClick={() => setDetailsOpen((o) => !o)}>
            <SlidersHorizontal aria-hidden /> Details
          </Button>
          {isArticle && !published && (
            <Button type="button" size="sm" disabled={working} onClick={() => setConfirmPublish(true)}>
              <Globe aria-hidden /> Publish
            </Button>
          )}
          {isArticle && published && (
            <Button type="button" size="sm" variant="secondary" disabled={working} onClick={doUnpublish}>
              <GlobeLock aria-hidden /> Unpublish
            </Button>
          )}
        </div>
      </div>

      <div className="space-y-4">
        {leaveWarning && (
          <FormAlert>
            Your latest changes could not be saved.{" "}
            <Link href="/write" className="font-medium underline underline-offset-4">
              Leave anyway
            </Link>
          </FormAlert>
        )}
        {notice && <FormAlert tone={notice.tone}>{notice.text}{notice.tone === "success" && published && (
          <>{" "}<Link href={`/p/${post.id}`} className="font-medium text-terracotta underline underline-offset-4">View public page</Link></>
        )}</FormAlert>}
        {confirmPublish && !published && (
          <div role="group" aria-label="Confirm publishing" className="space-y-3 rounded-2xl bg-sand p-4 text-sm">
            <p>
              <strong>Publish this article?</strong> Anyone with the link will be able to read it, together with your name
              and photo. You can unpublish it at any time.
            </p>
            <div className="flex gap-2">
              <Button type="button" disabled={working} onClick={doPublish}>
                {publish.isPending ? "Publishing…" : "Publish now"}
              </Button>
              <Button type="button" variant="ghost" onClick={() => setConfirmPublish(false)}>
                Cancel
              </Button>
            </div>
          </div>
        )}
        {published && mode === "write" && (
          <p className="rounded-xl bg-terracotta/10 px-3.5 py-2.5 text-sm text-terracotta">
            This article is live: edits are visible to readers as soon as they save.
          </p>
        )}

        {detailsOpen && (
          <section aria-label="Post details" className="space-y-5 rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
            <div className="grid gap-4 sm:grid-cols-2">
              <SelectField label="Category" value={draft.category} disabled={working} onChange={(e) => change({ category: e.target.value })}>
                <option value="">No category</option>
                {categories.data?.map((c) => (
                  <option key={c.slug} value={c.slug}>
                    {c.name}
                  </option>
                ))}
              </SelectField>
              {published ? (
                <div className="space-y-1.5">
                  <p className="text-sm leading-none font-medium">Visibility</p>
                  <p className="pt-2 text-sm text-muted-foreground">Public. Unpublish to change it.</p>
                </div>
              ) : (
                <SelectField
                  label="Save as"
                  value={draft.status}
                  disabled={working}
                  onChange={(e) => change({ status: e.target.value as PostDraft["status"] })}
                >
                  <option value="DRAFT">{STATUS_LABEL.DRAFT} (still writing)</option>
                  <option value="PRIVATE">{STATUS_LABEL.PRIVATE} (finished, only me)</option>
                </SelectField>
              )}
            </div>
            <TagInput tags={draft.tags} onChange={(tags) => change({ tags })} suggestions={myTags.data?.map((t) => t.name)} disabled={working} />
            {isArticle ? (
              <CoverPicker
                coverUrl={coverUrl}
                disabled={working}
                onChange={(file) => {
                  setCoverUrl(file?.url);
                  change({ coverFileId: file ? (file.id ?? fileIdFromUrl(file.url)) : null });
                }}
              />
            ) : (
              <p className="text-sm text-muted-foreground">
                Journal entries are always private and cannot be published. Only you can ever read them.
              </p>
            )}
            <div className="border-t border-border pt-4">
              <ConfirmButton
                label="Delete this post"
                confirmLabel="Yes, delete permanently"
                disabled={working}
                onConfirm={() => remove.mutate(post.id, { onSuccess: () => router.push("/write") })}
              />
            </div>
          </section>
        )}

        {mode === "write" ? (
          <>
            {isArticle && coverUrl && !detailsOpen && (
              // eslint-disable-next-line @next/next/no-img-element -- same-origin, access-controlled file
              <img src={coverUrl} alt="" className="aspect-[16/7] w-full rounded-3xl object-cover" />
            )}
            <input
              aria-label="Title"
              value={draft.title}
              maxLength={200}
              readOnly={working}
              placeholder={isArticle ? "Untitled article" : "Untitled entry"}
              dir="auto"
              onChange={(e) => change({ title: e.target.value })}
              className="w-full bg-transparent font-heading text-4xl leading-tight font-semibold outline-none placeholder:text-muted-foreground/40 sm:text-5xl"
            />
            <input
              aria-label="Subtitle"
              value={draft.subtitle}
              maxLength={300}
              readOnly={working}
              placeholder="Add a subtitle"
              dir="auto"
              onChange={(e) => change({ subtitle: e.target.value })}
              className="w-full bg-transparent text-xl text-muted-foreground outline-none placeholder:text-muted-foreground/40"
            />
            <EditorToolbar onAction={format} disabled={working} />
            <Textarea
              ref={textarea}
              aria-label="Content"
              value={draft.content}
              maxLength={100_000}
              readOnly={working}
              placeholder="Start writing. Markdown works: **bold**, _italic_, # headings, > quotes, - lists."
              dir="auto"
              onChange={(e) => change({ content: e.target.value })}
              onKeyDown={onKeyDown}
              className="min-h-[55vh] resize-none border-0 bg-transparent px-0 text-lg leading-8 shadow-none focus-visible:ring-0 dark:bg-transparent"
            />
          </>
        ) : (
          <article aria-label="Preview">
            {isArticle && coverUrl && (
              // eslint-disable-next-line @next/next/no-img-element -- same-origin, access-controlled file
              <img src={coverUrl} alt="" className="mb-8 aspect-[16/7] w-full rounded-3xl object-cover" />
            )}
            <h1 className="font-heading text-4xl leading-tight font-semibold sm:text-5xl">{draft.title || "Untitled"}</h1>
            {draft.subtitle && <p dir="auto" className="mt-3 text-xl text-muted-foreground">{draft.subtitle}</p>}
            <div className="mt-8">
              {draft.content.trim() ? (
                <Markdown>{draft.content}</Markdown>
              ) : (
                <p className="text-muted-foreground">Nothing to preview yet.</p>
              )}
            </div>
          </article>
        )}

        <p className="text-xs text-muted-foreground">
          {wordCount} {wordCount === 1 ? "word" : "words"}
        </p>
      </div>
    </div>
  );
}
