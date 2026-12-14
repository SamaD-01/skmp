// src/app/core/services/company.service.ts
import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, BehaviorSubject } from 'rxjs';
import { tap, catchError } from 'rxjs/operators';
import { throwError } from 'rxjs';

export interface Company {
  id?: string;
  name: string;
  email: string;
  loginEmail: string;
  phone?: string;
  address?: string;
  website?: string;
  description?: string;
  logo?: string;
  contactPerson?: string;
  status: 'active' | 'inactive';
  createdAt?: Date;
  updatedAt?: Date;
  // Password only for create/update operations
  password?: string;
}

export interface CompanyCreateRequest {
  name: string;
  email: string;
  loginEmail: string;
  password: string;
  phone?: string;
  address?: string;
  website?: string;
  description?: string;
  logo?: string;
  contactPerson?: string;
  status: 'active' | 'inactive';
}

export interface CompanyUpdateRequest {
  name: string;
  email: string;
  loginEmail: string;
  password?: string; // Optional for updates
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
  private readonly API_URL = 'http://localhost:8080/api/companies'; // Verify this matches your Spring Boot backend 
  private companiesSubject = new BehaviorSubject<Company[]>([]);
  public companies$ = this.companiesSubject.asObservable();

  constructor(private http: HttpClient) {}

  // Simple method to get all companies without pagination
  getAllCompanies(): Observable<Company[]> {
    console.log('CompanyService: Making request to:', this.API_URL);
    return this.http.get<Company[]>(this.API_URL).pipe(
      tap(companies => {
        console.log('CompanyService: Companies loaded successfully:', companies);
        this.companiesSubject.next(companies);
      }),
      catchError(this.handleError)
    );
  }

  // Get all companies with pagination
  getCompanies(page = 0, size = 10, sortBy = 'name', sortDir = 'asc'): Observable<Company[]> {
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

  // Reset company password
  resetCompanyPassword(id: string, password: string): Observable<void> {
    return this.http.patch<void>(`${this.API_URL}/${id}/reset-password`, { password }).pipe(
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

  private handleError(error: any): Observable<never> {
    console.error('CompanyService: An error occurred:', error);
    console.error('CompanyService: Error status:', error.status);
    console.error('CompanyService: Error message:', error.message);
    console.error('CompanyService: Error details:', error);
    
    // Handle network errors
    if (error.status === 0) {
      console.error('CompanyService: Network error - check if backend is running and CORS is configured');
      return throwError(() => new Error('Network error: Unable to connect to server. Please check if the backend is running.'));
    }
    
    // Handle specific error cases
    if (error.status === 409) {
      return throwError(() => new Error('Email already exists'));
    } else if (error.status === 404) {
      return throwError(() => new Error('Company not found'));
    } else if (error.status === 401) {
      console.error('CompanyService: Unauthorized - check if JWT token is valid');
      return throwError(() => new Error('Unauthorized access - please check your authentication'));
    } else if (error.status === 403) {
      return throwError(() => new Error('Access forbidden'));
    } else if (error.status === 400 && error.error?.fieldErrors) {
      const errorMessages = Object.values(error.error.fieldErrors).join(', ');
      return throwError(() => new Error(`Validation errors: ${errorMessages}`));
    }
    
    return throwError(() => new Error(`Server error (${error.status}): ${error.message || 'An unexpected error occurred'}`));
  }
}