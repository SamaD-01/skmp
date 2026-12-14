import { HttpInterceptorFn, HttpRequest, HttpHandlerFn, HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { Observable, throwError } from 'rxjs';
import { catchError, switchMap } from 'rxjs/operators';
import { AuthService } from '../services/auth.service';

export const authInterceptor: HttpInterceptorFn = (
  req: HttpRequest<unknown>,
  next: HttpHandlerFn
): Observable<any> => {
  const authService = inject(AuthService);
  const token = authService.getToken();
  
  console.log('AuthInterceptor: Request URL:', req.url);
  console.log('AuthInterceptor: Token found:', !!token);
  
  if (token) {
    req = req.clone({
      setHeaders: {
        Authorization: `Bearer ${token}`
      }
    });
    console.log('AuthInterceptor: Added Authorization header');
  } else {
    console.log('AuthInterceptor: No token found, proceeding without Authorization header');
  }

  return next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      console.log('AuthInterceptor: Error occurred:', error.status, error.message);
      if (error.status === 401 && token) {
        console.log('AuthInterceptor: Attempting token refresh...');
        return authService.refreshToken().pipe(
          switchMap(() => {
            const newToken = authService.getToken();
            const newReq = req.clone({
              setHeaders: {
                Authorization: `Bearer ${newToken}`
              }
            });
            return next(newReq);
          }),
          catchError(() => {
            console.log('AuthInterceptor: Token refresh failed, logging out');
            authService.logout();
            return throwError(() => error);
          })
        );
      }
      return throwError(() => error);
    })
  );
};