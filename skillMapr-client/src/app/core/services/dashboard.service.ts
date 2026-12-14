import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_URL } from '../api.config';
import { CompanyDashboard, MyDashboard, PlatformDashboard } from '../models';

@Injectable({ providedIn: 'root' })
export class DashboardService {
  private http = inject(HttpClient);

  platform(): Observable<PlatformDashboard> {
    return this.http.get<PlatformDashboard>(`${API_URL}/dashboard/platform`);
  }

  company(): Observable<CompanyDashboard> {
    return this.http.get<CompanyDashboard>(`${API_URL}/dashboard/company`);
  }

  me(): Observable<MyDashboard> {
    return this.http.get<MyDashboard>(`${API_URL}/dashboard/me`);
  }
}
