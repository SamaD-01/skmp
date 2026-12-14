// src/app/core/services/company.service.ts
import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, BehaviorSubject } from 'rxjs';
import { tap, catchError } from 'rxjs/operators';
import { throwError } from 'rxjs';
import { API_URL } from '../api.config';
import { errorMessage } from '../http-error';
import { AppUser } from '../models';

export interface Company {
  id?: string;
  name: string;
  email: string;
  phone?: string;
  address?: string;
  website?: string;
  description?: string;
  logo?: string;
  contactPerson?: string;
  status: 'active' | 'inactive' | 'archived';
  createdAt?: Date;
  updatedAt?: Date;
  archivedAt?: Date | null;
}

export interface CompanyCreateRequest {
  name: string;
  email: string;
  phone?: string;
  address?: string;
  website?: string;
  description?: string;
  logo?: string;
  contactPerson?: string;
  status: 'active' | 'inactive';
  // First Company Administrator (individual account)
  adminFullName: string;
  adminEmail: string;
  adminPassword: string;
}

export interface CompanyUpdateRequest {
  name: string;
  email: string;
  phone?: string;
  address?: string;
  website?: string;
  description?: string;
  logo?: string;
  contactPerson?: string;
  status?: 'active' | 'inactive';
}

@Injectable({
  providedIn: 'root'
})
export class CompanyService {
  private readonly API_URL = `${API_URL}/companies`;
  private companiesSubject = new BehaviorSubject<Company[]>([]);
  public companies$ = this.companiesSubject.asObservable();

  constructor(private http: HttpClient) {}

  // Simple method to get all companies without pagination
  getAllCompanies(): Observable<Company[]> {
    return this.http.get<Company[]>(this.API_URL).pipe(
      tap(companies => {
        this.companiesSubject.next(companies);
      }),
      catchError(this.handleError)
    );
  }

  // Get all companies with pagination
  getCompanies(page = 0, size = 100, sortBy = 'name', sortDir = 'asc'): Observable<Company[]> {
    const params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString())
      .set('sortBy', sortBy)
      .set('sortDir', sortDir);

    return this.http.get<Company[]>(this.API_URL, { 
      params
    }).pipe(
      tap(companies => this.companiesSubject.next(companies)),
      catchError(this.handleError)
    );
  }

  // Get company by ID
  getCompanyById(id: string): Observable<Company> {
    return this.http.get<Company>(`${this.API_URL}/${id}`).pipe(
      catchError(this.handleError)
    );
  }

  // Create new company
  createCompany(company: CompanyCreateRequest): Observable<Company> {
    return this.http.post<Company>(this.API_URL, company).pipe(
      tap(() => this.refreshCompanies()),
      catchError(this.handleError)
    );
  }

  // Update company
  updateCompany(id: string, company: CompanyUpdateRequest): Observable<Company> {
    return this.http.put<Company>(`${this.API_URL}/${id}`, company).pipe(
      tap(() => this.refreshCompanies()),
      catchError(this.handleError)
    );
  }

  // Delete company
  deleteCompany(id: string): Observable<void> {
    return this.http.delete<void>(`${this.API_URL}/${id}`).pipe(
      tap(() => this.refreshCompanies()),
      catchError(this.handleError)
    );
  }

  // Update company status
  updateCompanyStatus(id: string, status: 'active' | 'inactive'): Observable<Company> {
    return this.http.patch<Company>(`${this.API_URL}/${id}/status`, { status }).pipe(
      tap(() => this.refreshCompanies()),
      catchError(this.handleError)
    );
  }

  // Search companies
  searchCompanies(query: string, page = 0, size = 10): Observable<Company[]> {
    const params = new HttpParams()
      .set('q', query)
      .set('page', page.toString())
      .set('size', size.toString());

    return this.http.get<Company[]>(`${this.API_URL}/search`, { 
      params
    }).pipe(
      catchError(this.handleError)
    );
  }

  private refreshCompanies(): void {
    this.getAllCompanies().subscribe();
  }

  /** SA: archived companies are hidden unless status === 'archived'. Loads up to 100 (server maximum). */
  listCompanies(status?: 'active' | 'inactive' | 'archived'): Observable<Company[]> {
    let params = new HttpParams().set('size', 100).set('sortBy', 'name');
    if (status) params = params.set('status', status);
    return this.http.get<Company[]>(this.API_URL, { params }).pipe(catchError(this.handleError));
  }

  /** Archiving replaces hard deletion: accounts are blocked, data is kept, the company can be restored. */
  archiveCompany(id: string): Observable<void> {
    return this.deleteCompany(id);
  }

  restoreCompany(id: string): Observable<Company> {
    return this.http.post<Company>(`${this.API_URL}/${id}/restore`, {}).pipe(catchError(this.handleError));
  }

  getAdmins(id: string): Observable<AppUser[]> {
    return this.http.get<AppUser[]>(`${this.API_URL}/${id}/admins`).pipe(catchError(this.handleError));
  }

  private handleError(error: unknown): Observable<never> {
    return throwError(() => new Error(errorMessage(error)));
  }
}
