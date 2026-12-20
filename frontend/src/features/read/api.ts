import { api } from "@/lib/api/client";
import type { PageResponse } from "@/lib/api/types";
import type {
  Book,
  BookFilters,
  BookInput,
  BookSummary,
  CategoryCount,
  Note,
  NoteInput,
  NoteType,
  ReadingList,
  ReadingListSummary,
  ReadingStats,
  SavedLink,
} from "./types";

export type UploadedFile = { id: string; url: string };

export function fileIdFromUrl(url: string | undefined): string | undefined {
  return url ? url.split("/").pop() : undefined;
}

/**
 * A full PUT body built from the book as the server last returned it, with some fields changed.
 * The server clears every optional field that is absent, so nothing may be dropped by accident.
 */
export function toBookInput(book: Book, changes: Partial<BookInput> = {}): BookInput {
  return {
    title: book.title,
    author: book.author,
    category: book.category,
    totalPages: book.totalPages,
    status: book.status,
    rating: book.rating,
    review: book.review,
    startedOn: book.startedOn,
    finishedOn: book.finishedOn,
    coverFileId: fileIdFromUrl(book.coverUrl),
    version: book.version,
    ...changes,
  };
}

export const readApi = {
  listBooks: (f: BookFilters) => api.get<PageResponse<BookSummary>>("/books", { query: { ...f } }),
  getBook: (id: string) => api.get<Book>(`/books/${id}`),
  createBook: (input: BookInput) => api.post<Book>("/books", input),
  updateBook: (id: string, input: BookInput) => api.put<Book>(`/books/${id}`, input),
  deleteBook: (id: string) => api.delete(`/books/${id}`),
  setProgress: (id: string, currentPage: number) => api.put<Book>(`/books/${id}/progress`, { currentPage }),
  stats: () => api.get<ReadingStats>("/books/stats"),
  categories: () => api.get<CategoryCount[]>("/books/categories"),
  uploadCover: (file: File) => {
    const form = new FormData();
    form.append("file", file);
    form.append("purpose", "BOOK_COVER");
    return api.post<UploadedFile>("/files", form);
  },

  notes: (bookId: string, type?: NoteType) => api.get<Note[]>(`/books/${bookId}/notes`, { query: { type } }),
  addNote: (bookId: string, input: NoteInput) => api.post<Note>(`/books/${bookId}/notes`, input),
  updateNote: (bookId: string, id: string, input: NoteInput) => api.put<Note>(`/books/${bookId}/notes/${id}`, input),
  deleteNote: (bookId: string, id: string) => api.delete(`/books/${bookId}/notes/${id}`),

  links: (f: { read?: boolean; q?: string; page?: number; size?: number }) =>
    api.get<PageResponse<SavedLink>>("/reading-links", { query: { ...f } }),
  saveLink: (input: { url: string; title?: string; note?: string }) => api.post<SavedLink>("/reading-links", input),
  updateLink: (id: string, input: { title?: string; note?: string; read?: boolean }) =>
    api.put<SavedLink>(`/reading-links/${id}`, input),
  deleteLink: (id: string) => api.delete(`/reading-links/${id}`),

  lists: () => api.get<ReadingListSummary[]>("/reading-lists"),
  list: (id: string) => api.get<ReadingList>(`/reading-lists/${id}`),
  createList: (input: { name: string; description?: string }) => api.post<ReadingList>("/reading-lists", input),
  updateList: (id: string, input: { name: string; description?: string }) =>
    api.put<ReadingList>(`/reading-lists/${id}`, input),
  deleteList: (id: string) => api.delete(`/reading-lists/${id}`),
  addToList: (id: string, bookId: string) => api.post<ReadingList>(`/reading-lists/${id}/books`, { bookId }),
  removeFromList: (id: string, bookId: string) => api.delete<ReadingList>(`/reading-lists/${id}/books/${bookId}`),
  reorderList: (id: string, bookIds: string[]) => api.put<ReadingList>(`/reading-lists/${id}/books/order`, { bookIds }),
};
