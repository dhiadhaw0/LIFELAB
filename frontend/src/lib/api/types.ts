/** Mirrors com.lifelab.common.response.PageResponse on the backend. */
export type PageResponse<T> = {
  items: T[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
  last: boolean;
};
