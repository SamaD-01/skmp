import { HttpErrorResponse } from '@angular/common/http';

/**
 * Turns a backend error ({status, message, fieldErrors?}) into one readable sentence.
 * Never surfaces stack traces or raw server internals.
 */
export function errorMessage(err: unknown, fallback = 'Something went wrong. Please try again.'): string {
  if (err instanceof HttpErrorResponse) {
    if (err.status === 0) {
      return 'Cannot reach the server. Check your connection and try again.';
    }
    const body = err.error;
    if (body && typeof body === 'object') {
      const fields = body.fieldErrors as Record<string, string> | undefined;
      if (fields && Object.keys(fields).length) {
        return Object.entries(fields).map(([f, m]) => `${f}: ${m}`).join(' · ');
      }
      if (typeof body.message === 'string' && body.message) {
        return body.message;
      }
    }
    if (err.status === 403) return 'You do not have permission to do this.';
    if (err.status === 404) return 'This item no longer exists or is not available to you.';
  }
  if (err instanceof Error && err.message) {
    return err.message;
  }
  return fallback;
}
