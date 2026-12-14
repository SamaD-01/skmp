import { Component } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';

@Component({
  selector: 'app-unauthorized',
  template: `
    <div class="min-h-screen bg-gray-900 flex items-center justify-center p-4">
      <div class="max-w-md w-full bg-gray-800 rounded-lg p-8 text-center">
        <div class="mb-6">
          <i class="fas fa-lock text-red-400 text-6xl mb-4"></i>
          <h1 class="text-2xl font-bold text-white mb-2">Access Denied</h1>
          <p class="text-gray-400">You don't have permission to access this page.</p>
        </div>
        
        <div class="space-y-3">
          <button 
            (click)="goToDashboard()" 
            class="w-full bg-purple-600 hover:bg-purple-700 text-white py-2 px-4 rounded-lg transition-colors">
            Go to Dashboard
          </button>
          <button 
            (click)="logout()" 
            class="w-full bg-gray-700 hover:bg-gray-600 text-white py-2 px-4 rounded-lg transition-colors">
            Logout
          </button>
        </div>
      </div>
    </div>
  `,
  styles: []
})
export class UnauthorizedComponent {
  constructor(
    private router: Router,
    private authService: AuthService
  ) {}

  goToDashboard(): void {
    const user = this.authService.getCurrentUser();
    switch (user?.role) {
      case 'SUPER_ADMIN':
        this.router.navigate(['/admin/dashboard']);
        break;
      case 'COMPANY_ADMIN':
        this.router.navigate(['/corp/dashboard']);
        break;
      case 'USER':
        this.router.navigate(['/dashboard']);
        break;
      default:
        this.router.navigate(['/']);
    }
  }

  logout(): void {
    this.authService.logout();
  }
}
