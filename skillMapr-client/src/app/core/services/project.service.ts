import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_URL } from '../api.config';
import { JoinRequest, JoinRequestStatus, Project, ProjectAssignment, ProjectRequestBody } from '../models';

/** Company Administrator: projects of the own company and their staffing. */
@Injectable({ providedIn: 'root' })
export class ProjectService {
  private http = inject(HttpClient);
  private url = `${API_URL}/projects`;

  list(): Observable<Project[]> {
    const params = new HttpParams().set('size', 100).set('sortBy', 'name');
    return this.http.get<Project[]>(this.url, { params });
  }

  get(id: number): Observable<Project> {
    return this.http.get<Project>(`${this.url}/${id}`);
  }

  create(body: ProjectRequestBody): Observable<Project> {
    return this.http.post<Project>(this.url, body);
  }

  update(id: number, body: Partial<ProjectRequestBody>): Observable<Project> {
    return this.http.put<Project>(`${this.url}/${id}`, body);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }

  requests(status: JoinRequestStatus = 'PENDING'): Observable<JoinRequest[]> {
    return this.http.get<JoinRequest[]>(`${this.url}/requests`, { params: { status } });
  }

  projectRequests(projectId: number): Observable<JoinRequest[]> {
    return this.http.get<JoinRequest[]>(`${this.url}/${projectId}/requests`);
  }

  approve(requestId: number, reason?: string | null): Observable<JoinRequest> {
    return this.http.post<JoinRequest>(`${this.url}/requests/${requestId}/approve`, { reason: reason || null });
  }

  reject(requestId: number, reason?: string | null): Observable<JoinRequest> {
    return this.http.post<JoinRequest>(`${this.url}/requests/${requestId}/reject`, { reason: reason || null });
  }

  assignments(projectId: number): Observable<ProjectAssignment[]> {
    return this.http.get<ProjectAssignment[]>(`${this.url}/${projectId}/assignments`);
  }

  assign(projectId: number, userId: number): Observable<ProjectAssignment> {
    return this.http.post<ProjectAssignment>(`${this.url}/${projectId}/assignments`, { userId });
  }

  unassign(projectId: number, userId: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${projectId}/assignments/${userId}`);
  }
}
