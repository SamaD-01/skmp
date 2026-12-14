import { HttpInterceptorFn, HttpRequest, HttpHandlerFn, HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { Observable, throwError } from 'rxjs';
import { catchError, switchMap } from 'rxjs/operators';
import { AuthService } from '../services/auth.service';

/**
 * Adds the access token and, on a 401, tries one token refresh and retries the request.
 * Auth endpoints themselves are never retried (prevents refresh loops).
 */
export const authInterceptor: HttpInterceptorFn = (
  req: HttpRequest<unknown>,
  next: HttpHandlerFn
): Observable<any> => {
  const authService = inject(AuthService);
  const token = authService.getToken();
  const isAuthEndpoint = req.url.includes('/api/auth/');

  const withToken = (r: HttpRequest<unknown>, t: string | null) =>
    t && !isAuthEndpoint ? r.clone({ setHeaders: { Authorization: `Bearer ${t}` } }) : r;

  return next(withToken(req, token)).pipe(
    catchError((error: HttpErrorResponse) => {
      if (error.status !== 401 || !token || isAuthEndpoint) {
        return throwError(() => error);
      }
      return authService.refreshToken().pipe(
        switchMap(() => next(withToken(req, authService.getToken()))),
        catchError(() => {
          authService.logout();
          return throwError(() => error);
        })
      );
    })
  );
};
