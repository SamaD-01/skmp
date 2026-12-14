  import { Injectable } from '@angular/core';
  import { CanActivate, Router, ActivatedRouteSnapshot, RouterStateSnapshot } from '@angular/router';
  import { AuthService } from '../services/auth.service';

  @Injectable({
    providedIn: 'root'
  })
  export class AuthGuard implements CanActivate {
    constructor(
      private authService: AuthService,
      private router: Router
    ) {}

    canActivate(route: ActivatedRouteSnapshot, state: RouterStateSnapshot): boolean {
      const isAuthenticated = this.authService.isAuthenticated();
      
      if (!isAuthenticated) {
        this.router.navigate(['/auth/login']);
        return false;
      }

      // Check role-based access
      const currentUser = this.authService.getCurrentUser();
      const requiredRole = route.data?.['role'];
      
      if (requiredRole && currentUser?.role !== requiredRole) {
        this.router.navigate(['/unauthorized']);
        return false;
      }

      return true;
    }
  }

  // src/app/features/auth/guards/guest.guard.ts
  @Injectable({
    providedIn: 'root'
  })
  export class GuestGuard implements CanActivate {
    constructor(
      private authService: AuthService,
      private router: Router
    ) {}

    canActivate(): boolean {
      const isAuthenticated = this.authService.isAuthenticated();
      
      if (isAuthenticated) {
        const user = this.authService.getCurrentUser();
        switch (user?.role) {
          case 'SUPER_ADMIN':
            this.router.navigate(['/admin/dashboard']);
            break;
          case 'COMPANY_ADMIN':
            this.router.navigate(['/corp/dashboard']);
            break;
          case 'USER':
            this.router.navigate(['/me/dashboard']);
            break;
          default:
            this.router.navigate(['/']);
        }
        return false;
      }
      
      return true;
    }
  }