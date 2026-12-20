import Link from "next/link";
import type { ReactNode } from "react";
import { pageProgress } from "../format";
import type { BookSummary } from "../types";
import { BookCover } from "./book-cover";
import { BookStatusBadge } from "./book-status-badge";
import { ProgressBar } from "./progress-bar";
import { RatingDisplay } from "./star-rating";

export function BookCard({ book, actions }: { book: BookSummary; actions?: ReactNode }) {
  return (
    <li className="flex gap-4 rounded-3xl bg-card p-4 shadow-soft ring-1 ring-border transition hover:ring-terracotta/40">
      <BookCover url={book.coverUrl} title={book.title} className="w-20 shrink-0 sm:w-24" />
      <div className="flex min-w-0 flex-1 flex-col gap-2">
        <div className="min-w-0">
          <Link
            href={`/read/${book.id}`}
            className="block truncate font-heading text-lg font-semibold hover:text-terracotta focus-visible:text-terracotta focus-visible:outline-none"
          >
            {book.title}
          </Link>
          {book.author && <p className="truncate text-sm text-muted-foreground">{book.author}</p>}
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <BookStatusBadge status={book.status} />
          <RatingDisplay value={book.rating} />
          {book.category && <span className="text-xs text-muted-foreground">{book.category}</span>}
        </div>
        {book.status !== "PLANNED" && (
          <div className="mt-auto space-y-1">
            <ProgressBar percent={book.progressPercent} label={`Progress in ${book.title}`} />
            <p className="text-xs text-muted-foreground">{pageProgress(book.currentPage, book.totalPages)}</p>
          </div>
        )}
        {actions}
      </div>
    </li>
  );
}
