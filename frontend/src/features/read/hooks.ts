"use client";

import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { readApi } from "./api";
import type { Book, BookFilters, BookInput, NoteInput, NoteType } from "./types";

export const booksKey = ["books"] as const;
export const bookKey = (id: string) => ["book", id] as const;
export const notesKey = (bookId: string) => ["book", bookId, "notes"] as const;
export const linksKey = ["reading-links"] as const;
export const listsKey = ["reading-lists"] as const;
export const listKey = (id: string) => ["reading-list", id] as const;

export function useBooks(filters: BookFilters) {
  return useQuery({
    queryKey: [...booksKey, "list", filters],
    queryFn: () => readApi.listBooks(filters),
    placeholderData: keepPreviousData,
  });
}

export function useBook(id: string) {
  return useQuery({ queryKey: bookKey(id), queryFn: () => readApi.getBook(id), retry: false, staleTime: 0 });
}

export function useReadingStats() {
  return useQuery({ queryKey: [...booksKey, "stats"], queryFn: readApi.stats });
}

export function useBookCategories() {
  return useQuery({ queryKey: [...booksKey, "categories"], queryFn: readApi.categories });
}

/** Everything that shows books, counts or progress is refreshed together after a change. */
function useRefreshLibrary() {
  const qc = useQueryClient();
  return () => {
    qc.invalidateQueries({ queryKey: booksKey });
    qc.invalidateQueries({ queryKey: listsKey });
    qc.invalidateQueries({ queryKey: ["reading-list"] });
  };
}

export function useCreateBook() {
  const qc = useQueryClient();
  const refresh = useRefreshLibrary();
  return useMutation({
    mutationFn: (input: BookInput) => readApi.createBook(input),
    onSuccess: (book) => {
      qc.setQueryData(bookKey(book.id), book);
      refresh();
    },
  });
}

/** Saves a full replacement of the book. The server returns the new version, which replaces the cached one. */
export function useUpdateBook(id: string) {
  const qc = useQueryClient();
  const refresh = useRefreshLibrary();
  return useMutation({
    mutationFn: (input: BookInput) => readApi.updateBook(id, input),
    onSuccess: (book) => {
      qc.setQueryData(bookKey(id), book);
      refresh();
    },
  });
}

export function useSetProgress(id: string) {
  const qc = useQueryClient();
  const refresh = useRefreshLibrary();
  return useMutation({
    mutationFn: (page: number) => readApi.setProgress(id, page),
    onSuccess: (book: Book) => {
      qc.setQueryData(bookKey(id), book);
      refresh();
    },
  });
}

export function useDeleteBook() {
  const qc = useQueryClient();
  const refresh = useRefreshLibrary();
  return useMutation({
    mutationFn: (id: string) => readApi.deleteBook(id),
    onSuccess: (_, id) => {
      qc.removeQueries({ queryKey: bookKey(id) });
      refresh();
    },
  });
}

// ---------- notes ----------

export function useNotes(bookId: string, type?: NoteType) {
  return useQuery({ queryKey: [...notesKey(bookId), type ?? "all"], queryFn: () => readApi.notes(bookId, type) });
}

export function useNoteMutations(bookId: string) {
  const qc = useQueryClient();
  const done = () => {
    qc.invalidateQueries({ queryKey: notesKey(bookId) });
    qc.invalidateQueries({ queryKey: [...booksKey, "stats"] });
  };
  return {
    add: useMutation({ mutationFn: (i: NoteInput) => readApi.addNote(bookId, i), onSuccess: done }),
    update: useMutation({
      mutationFn: ({ id, input }: { id: string; input: NoteInput }) => readApi.updateNote(bookId, id, input),
      onSuccess: done,
    }),
    remove: useMutation({ mutationFn: (id: string) => readApi.deleteNote(bookId, id), onSuccess: done }),
  };
}

// ---------- saved links ----------

export function useLinks(filters: { read?: boolean; q?: string; page?: number; size?: number }) {
  return useQuery({
    queryKey: [...linksKey, filters],
    queryFn: () => readApi.links(filters),
    placeholderData: keepPreviousData,
  });
}

export function useLinkMutations() {
  const qc = useQueryClient();
  const done = () => {
    qc.invalidateQueries({ queryKey: linksKey });
    qc.invalidateQueries({ queryKey: [...booksKey, "stats"] });
  };
  return {
    save: useMutation({ mutationFn: readApi.saveLink, onSuccess: done }),
    update: useMutation({
      mutationFn: ({ id, input }: { id: string; input: { title?: string; note?: string; read?: boolean } }) =>
        readApi.updateLink(id, input),
      onSuccess: done,
    }),
    remove: useMutation({ mutationFn: readApi.deleteLink, onSuccess: done }),
  };
}

// ---------- reading lists ----------

export function useLists() {
  return useQuery({ queryKey: listsKey, queryFn: readApi.lists });
}

export function useList(id: string) {
  return useQuery({ queryKey: listKey(id), queryFn: () => readApi.list(id), retry: false });
}

export function useListMutations() {
  const qc = useQueryClient();
  const refresh = () => {
    qc.invalidateQueries({ queryKey: listsKey });
    qc.invalidateQueries({ queryKey: ["reading-list"] });
  };
  return {
    create: useMutation({ mutationFn: readApi.createList, onSuccess: refresh }),
    update: useMutation({
      mutationFn: ({ id, input }: { id: string; input: { name: string; description?: string } }) =>
        readApi.updateList(id, input),
      onSuccess: refresh,
    }),
    remove: useMutation({ mutationFn: readApi.deleteList, onSuccess: refresh }),
    add: useMutation({
      mutationFn: ({ id, bookId }: { id: string; bookId: string }) => readApi.addToList(id, bookId),
      onSuccess: refresh,
    }),
    removeBook: useMutation({
      mutationFn: ({ id, bookId }: { id: string; bookId: string }) => readApi.removeFromList(id, bookId),
      onSuccess: refresh,
    }),
    reorder: useMutation({
      mutationFn: ({ id, bookIds }: { id: string; bookIds: string[] }) => readApi.reorderList(id, bookIds),
      onSuccess: (list) => {
        qc.setQueryData(listKey(list.id), list);
        refresh();
      },
    }),
  };
}
