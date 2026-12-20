/** Mirrors com.lifelab.read.dto.* on the backend. Null fields are omitted by the server. */
export type BookStatus = "PLANNED" | "READING" | "COMPLETED";
export type NoteType = "NOTE" | "QUOTE";

export const STATUS_LABEL: Record<BookStatus, string> = {
  PLANNED: "Want to read",
  READING: "Reading",
  COMPLETED: "Completed",
};

export type BookSummary = {
  id: string;
  title: string;
  author?: string;
  category?: string;
  status: BookStatus;
  currentPage: number;
  totalPages?: number;
  /** Absent when the page count is unknown. */
  progressPercent?: number;
  rating?: number;
  coverUrl?: string;
  startedOn?: string;
  finishedOn?: string;
  updatedAt: string;
};

export type Book = BookSummary & {
  review?: string;
  version: number;
  createdAt: string;
};

/** Body of POST/PUT /books. A PUT is a full replacement, so absent optional fields are cleared. */
export type BookInput = {
  title: string;
  author?: string;
  category?: string;
  totalPages?: number;
  status?: BookStatus;
  rating?: number;
  review?: string;
  startedOn?: string;
  finishedOn?: string;
  coverFileId?: string;
  version?: number;
};

export type BookFilters = {
  status?: BookStatus;
  category?: string;
  q?: string;
  minRating?: number;
  sort?: "updated" | "created" | "title" | "author" | "rating";
  dir?: "asc" | "desc";
  page?: number;
  size?: number;
};

export type Note = {
  id: string;
  bookId: string;
  type: NoteType;
  content: string;
  page?: number;
  createdAt: string;
  updatedAt: string;
};

export type NoteInput = { type: NoteType; content: string; page?: number };

export type SavedLink = {
  id: string;
  url: string;
  host: string;
  title: string;
  note?: string;
  read: boolean;
  readAt?: string;
  createdAt: string;
};

export type ReadingListSummary = {
  id: string;
  name: string;
  description?: string;
  bookCount: number;
  createdAt: string;
  updatedAt: string;
};

export type ReadingList = ReadingListSummary & { books: BookSummary[] };

export type CategoryCount = { category: string; count: number };

export type ReadingStats = {
  totalBooks: number;
  planned: number;
  reading: number;
  completed: number;
  totalPagesRead: number;
  pagesLast30Days: number;
  completedThisYear: number;
  averageRating?: number;
  notes: number;
  quotes: number;
  unreadLinks: number;
  readingNow: BookSummary[];
  completedPerMonth: { month: string; count: number }[];
  categories: CategoryCount[];
};
