import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_URL } from '../api.config';
import { AppUser, Role } from '../models';

export interface UserCreateBody {
  fullName: string;
  email: string;
  password: string;
  role?: Role;
  companyId?: number;
}

/** Account management. Scope (own company vs platform) is enforced by the backend. */
@Injectable({ providedIn: 'root' })
export class UsersService {
  private http = inject(HttpClient);
  private url = `${API_URL}/users`;

  me(): Observable<AppUser> {
    return this.http.get<AppUser>(`${this.url}/me`);
  }

  list(companyId?: number): Observable<AppUser[]> {
    let params = new HttpParams().set('size', 100);
    if (companyId != null) params = params.set('companyId', companyId);
    return this.http.get<AppUser[]>(this.url, { params });
  }

  get(id: number): Observable<AppUser> {
    return this.http.get<AppUser>(`${this.url}/${id}`);
  }

  create(body: UserCreateBody): Observable<AppUser> {
    return this.http.post<AppUser>(this.url, body);
  }

  update(id: number, body: { fullName: string; email: string }): Observable<AppUser> {
    return this.http.put<AppUser>(`${this.url}/${id}`, body);
  }

  setActive(id: number, active: boolean): Observable<AppUser> {
    return this.http.patch<AppUser>(`${this.url}/${id}/status`, { active });
  }

  resetPassword(id: number, password: string): Observable<void> {
    return this.http.patch<void>(`${this.url}/${id}/password`, { password });
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}
