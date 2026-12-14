import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, BehaviorSubject, tap, throwError } from 'rxjs';
import { Router } from '@angular/router';
import { API_BASE_URL, API_URL } from '../api.config';

export interface User {
  id: string;
  email?: string;
  domain?: string;
  role: 'SUPER_ADMIN' | 'COMPANY_ADMIN' | 'USER';
  name?: string;
  avatar?: string;
  company?: string;
  companyId?: string;
}

export interface AuthResponse {
  token: string;
  user: User;
  refreshToken?: string;
  message: string;
  success: boolean;
}

export interface LoginCredentials {
  email?: string;
  password: string;
  domain?: string;
}

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private readonly API_URL = `${API_URL}/auth`;
  private currentUserSubject = new BehaviorSubject<User | null>(null);
  public currentUser$ = this.currentUserSubject.asObservable();

  constructor(
    private http: HttpClient,
    private router: Router
  ) {
    this.loadStoredUser();
  }

  private loadStoredUser(): void {
    const token = localStorage.getItem('auth_token');
    const user = localStorage.getItem('current_user');
        
    if (token && user) {
      this.currentUserSubject.next(JSON.parse(user));
    }
  }

  /**
   * Every role signs in with an individual account through the same endpoint; the role comes
   * from the server response. The login page's role tabs only change labels.
   */
  login(credentials: LoginCredentials): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.API_URL}/login`, {
      email: credentials.email,
      password: credentials.password
    }).pipe(tap(response => this.handleAuthSuccess(response)));
  }

  loginSuperAdmin(credentials: LoginCredentials): Observable<AuthResponse> {
    return this.login(credentials);
  }

  loginCorp(credentials: LoginCredentials): Observable<AuthResponse> {
    return this.login(credentials);
  }

  loginUser(credentials: LoginCredentials): Observable<AuthResponse> {
    return this.login(credentials);
  }

  // OAuth Login - These need to redirect, not make AJAX calls
  loginWithGoogle(): void {
    // Redirect to OAuth2 authorization endpoint
    window.location.href = `${API_BASE_URL}/oauth2/authorization/google`;
  }

  loginWithGithub(): void {
    // Redirect to OAuth2 authorization endpoint  
    window.location.href = `${API_BASE_URL}/oauth2/authorization/github`;
  }

  // Password Reset
  forgotPassword(email: string): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(`${this.API_URL}/forgot-password`, { email });
  }

  resetPassword(token: string, password: string): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(`${this.API_URL}/reset-password`, { token, password });
  }

  // Logout
  logout(): void {
    localStorage.removeItem('auth_token');
    localStorage.removeItem('current_user');
    localStorage.removeItem('refresh_token');
    this.currentUserSubject.next(null);
    this.router.navigate(['/auth/login']);
  }

  // Token management
  getToken(): string | null {
    return localStorage.getItem('auth_token');
  }

  isAuthenticated(): boolean {
    const token = this.getToken();
    return !!token && !this.isTokenExpired(token);
  }

  private isTokenExpired(token: string): boolean {
    try {
      const payload = JSON.parse(atob(token.split('.')[1]));
      const expiry = payload.exp * 1000;
      return Date.now() > expiry;
    } catch {
      return true;
    }
  }

  getCurrentUser(): User | null {
    return this.currentUserSubject.value;
  }

  private handleAuthSuccess(response: AuthResponse): void {
    this.storeSession(response);
    this.redirectAfterLogin(response.user.role);
  }

  private storeSession(response: AuthResponse): void {
    localStorage.setItem('auth_token', response.token);
    localStorage.setItem('current_user', JSON.stringify(response.user));
        
    if (response.refreshToken) {
      localStorage.setItem('refresh_token', response.refreshToken);
    }
        
    this.currentUserSubject.next(response.user);
  }

  private redirectAfterLogin(role: string): void {
    switch (role) {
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
  }

  // Refresh token
  refreshToken(): Observable<AuthResponse> {
    const refreshToken = localStorage.getItem('refresh_token');
    if (!refreshToken) {
      return throwError(() => new Error('No refresh token'));
    }
    // Store the new tokens without navigating: the original request is retried by the interceptor.
    return this.http.post<AuthResponse>(`${this.API_URL}/refresh`, { refreshToken })
      .pipe(tap(response => this.storeSession(response)));
  }
}