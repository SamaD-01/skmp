import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';

const HOME: Record<string, string> = {
  SUPER_ADMIN: '/admin/dashboard',
  COMPANY_ADMIN: '/corp/dashboard',
  USER: '/me/dashboard',
};

/** Sends a signed-in user to their own role's home page (used by the legacy /dashboard URL). */
export const roleHomeGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (!auth.isAuthenticated()) {
    return router.parseUrl('/auth/login');
  }
  return router.parseUrl(HOME[auth.getCurrentUser()?.role ?? ''] ?? '/');
};
