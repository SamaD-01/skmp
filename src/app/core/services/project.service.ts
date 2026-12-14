import { Injectable } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError, map } from 'rxjs/operators';

export interface Project {
  id?: number;
  name: string;
  description?: string;
  status: 'active' | 'inactive' | 'completed' | 'on_hold';
  startDate?: string;
  endDate?: string;
  budget?: number;
  companyId: number;
  managerId?: number;
  teamMembers?: number[];
  skills?: string[];
  priority: 'low' | 'medium' | 'high' | 'critical';
  progress?: number;
  createdAt?: string;
  updatedAt?: string;
}

export interface ProjectCreateRequest {
  name: string;
  description?: string;
  status: 'active' | 'inactive' | 'completed' | 'on_hold';
  startDate?: string;
  endDate?: string;
  budget?: number;
  companyId: number;
  managerId?: number;
  teamMembers?: number[];
  skills?: string[];
  priority: 'low' | 'medium' | 'high' | 'critical';
}

export interface ProjectUpdateRequest {
  name?: string;
  description?: string;
  status?: 'active' | 'inactive' | 'completed' | 'on_hold';
  startDate?: string;
  endDate?: string;
  budget?: number;
  managerId?: number;
  teamMembers?: number[];
  skills?: string[];
  priority?: 'low' | 'medium' | 'high' | 'critical';
  progress?: number;
}

export interface ProjectResponse {
  success: boolean;
  message: string;
  data: Project | Project[];
  total?: number;
}

@Injectable({
  providedIn: 'root'
})
export class ProjectService {
  private readonly API_URL = 'http://localhost:8080/api/projects';

  constructor(private http: HttpClient) {}

  /**
   * Get all projects with optional filtering
   */
  getProjects(companyId?: number, status?: string, page?: number, size?: number): Observable<Project[]> {
    let url = this.API_URL;
    const params = new URLSearchParams();
    
    if (companyId) params.append('companyId', companyId.toString());
    if (status) params.append('status', status);
    if (page !== undefined) params.append('page', page.toString());
    if (size !== undefined) params.append('size', size.toString());
    
    if (params.toString()) {
      url += `?${params.toString()}`;
    }

    return this.http.get<ProjectResponse>(url).pipe(
      map(response => {
        if (response.success && Array.isArray(response.data)) {
          return response.data;
        }
        return [];
      }),
      catchError(this.handleError)
    );
  }

  /**
   * Get project by ID
   */
  getProjectById(id: number): Observable<Project> {
    return this.http.get<ProjectResponse>(`${this.API_URL}/${id}`).pipe(
      map(response => {
        if (response.success && !Array.isArray(response.data)) {
          return response.data;
        }
        throw new Error('Project not found');
      }),
      catchError(this.handleError)
    );
  }

  /**
   * Create new project
   */
  createProject(project: ProjectCreateRequest): Observable<Project> {
    return this.http.post<ProjectResponse>(this.API_URL, project).pipe(
      map(response => {
        if (response.success && !Array.isArray(response.data)) {
          return response.data;
        }
        throw new Error(response.message || 'Failed to create project');
      }),
      catchError(this.handleError)
    );
  }

  /**
   * Update existing project
   */
  updateProject(id: number, project: ProjectUpdateRequest): Observable<Project> {
    return this.http.put<ProjectResponse>(`${this.API_URL}/${id}`, project).pipe(
      map(response => {
        if (response.success && !Array.isArray(response.data)) {
          return response.data;
        }
        throw new Error(response.message || 'Failed to update project');
      }),
      catchError(this.handleError)
    );
  }

  /**
   * Delete project
   */
  deleteProject(id: number): Observable<boolean> {
    return this.http.delete<ProjectResponse>(`${this.API_URL}/${id}`).pipe(
      map(response => response.success),
      catchError(this.handleError)
    );
  }

  /**
   * Get projects by company ID
   */
  getProjectsByCompany(companyId: number): Observable<Project[]> {
    return this.getProjects(companyId);
  }

  /**
   * Get projects by manager ID
   */
  getProjectsByManager(managerId: number): Observable<Project[]> {
    return this.http.get<ProjectResponse>(`${this.API_URL}/manager/${managerId}`).pipe(
      map(response => {
        if (response.success && Array.isArray(response.data)) {
          return response.data;
        }
        return [];
      }),
      catchError(this.handleError)
    );
  }

  /**
   * Update project status
   */
  updateProjectStatus(id: number, status: 'active' | 'inactive' | 'completed' | 'on_hold'): Observable<Project> {
    return this.updateProject(id, { status });
  }

  /**
   * Update project progress
   */
  updateProjectProgress(id: number, progress: number): Observable<Project> {
    return this.updateProject(id, { progress });
  }

  /**
   * Add team member to project
   */
  addTeamMember(projectId: number, userId: number): Observable<Project> {
    return this.http.post<ProjectResponse>(`${this.API_URL}/${projectId}/team-members`, { userId }).pipe(
      map(response => {
        if (response.success && !Array.isArray(response.data)) {
          return response.data;
        }
        throw new Error(response.message || 'Failed to add team member');
      }),
      catchError(this.handleError)
    );
  }

  /**
   * Remove team member from project
   */
  removeTeamMember(projectId: number, userId: number): Observable<Project> {
    return this.http.delete<ProjectResponse>(`${this.API_URL}/${projectId}/team-members/${userId}`).pipe(
      map(response => {
        if (response.success && !Array.isArray(response.data)) {
          return response.data;
        }
        throw new Error(response.message || 'Failed to remove team member');
      }),
      catchError(this.handleError)
    );
  }

  /**
   * Search projects
   */
  searchProjects(query: string, companyId?: number): Observable<Project[]> {
    let url = `${this.API_URL}/search?q=${encodeURIComponent(query)}`;
    if (companyId) {
      url += `&companyId=${companyId}`;
    }

    return this.http.get<ProjectResponse>(url).pipe(
      map(response => {
        if (response.success && Array.isArray(response.data)) {
          return response.data;
        }
        return [];
      }),
      catchError(this.handleError)
    );
  }

  /**
   * Get project statistics
   */
  getProjectStats(companyId?: number): Observable<any> {
    let url = `${this.API_URL}/stats`;
    if (companyId) {
      url += `?companyId=${companyId}`;
    }

    return this.http.get<any>(url).pipe(
      catchError(this.handleError)
    );
  }

  /**
   * Handle HTTP errors
   */
  private handleError = (error: HttpErrorResponse): Observable<never> => {
    let errorMessage = 'An unknown error occurred';
    
    if (error.error instanceof ErrorEvent) {
      // Client-side error
      errorMessage = `Error: ${error.error.message}`;
    } else {
      // Server-side error
      if (error.status === 0) {
        errorMessage = 'Unable to connect to the server. Please check your connection.';
      } else if (error.status === 401) {
        errorMessage = 'Unauthorized. Please log in again.';
      } else if (error.status === 403) {
        errorMessage = 'Access denied. You do not have permission to perform this action.';
      } else if (error.status === 404) {
        errorMessage = 'Project not found.';
      } else if (error.status === 409) {
        errorMessage = 'Project with this name already exists.';
      } else if (error.status >= 500) {
        errorMessage = 'Server error. Please try again later.';
      } else if (error.error?.message) {
        errorMessage = error.error.message;
      } else {
        errorMessage = `Error ${error.status}: ${error.statusText}`;
      }
    }

    console.error('ProjectService Error:', error);
    return throwError(() => new Error(errorMessage));
  }
}
