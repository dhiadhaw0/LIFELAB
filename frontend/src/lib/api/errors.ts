export type FieldError = { field: string; message: string };

/** Normalised shape of every failed API call (server problem+json, network failure, bad body...). */
export class ApiError extends Error {
  readonly status: number;
  readonly code: string;
  readonly fieldErrors: FieldError[];

  constructor(init: { status: number; code: string; message: string; fieldErrors?: FieldError[] }) {
    super(init.message);
    this.name = "ApiError";
    this.status = init.status;
    this.code = init.code;
    this.fieldErrors = init.fieldErrors ?? [];
  }

  get isUnauthenticated() {
    return this.status === 401;
  }

  /** Map server-side field errors onto a React Hook Form `setError`-style callback. */
  applyToForm(setError: (field: string, error: { message: string }) => void) {
    for (const e of this.fieldErrors) setError(e.field, { message: e.message });
  }
}

export function isApiError(e: unknown): e is ApiError {
  return e instanceof ApiError;
}

export const NETWORK_ERROR_CODE = "NETWORK_ERROR";
