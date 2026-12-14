import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_URL } from '../api.config';
import { CollaboratorProject, JoinRequest, MyLearning } from '../models';

/** Collaborator self-service: own projects, join requests and learning. */
@Injectable({ providedIn: 'root' })
export class MyService {
  private http = inject(HttpClient);
  private url = `${API_URL}/me`;

  projects(): Observable<CollaboratorProject[]> {
    return this.http.get<CollaboratorProject[]>(`${this.url}/projects`);
  }

  project(id: number): Observable<CollaboratorProject> {
    return this.http.get<CollaboratorProject>(`${this.url}/projects/${id}`);
  }

  requestToJoin(projectId: number, message: string | null): Observable<JoinRequest> {
    return this.http.post<JoinRequest>(`${this.url}/projects/${projectId}/requests`, { message });
  }

  requests(): Observable<JoinRequest[]> {
    return this.http.get<JoinRequest[]>(`${this.url}/project-requests`);
  }

  withdraw(requestId: number): Observable<JoinRequest> {
    return this.http.post<JoinRequest>(`${this.url}/project-requests/${requestId}/withdraw`, {});
  }

  learning(): Observable<MyLearning[]> {
    return this.http.get<MyLearning[]>(`${this.url}/learning`);
  }

  setStep(assignmentId: number, stepId: number, done: boolean): Observable<MyLearning> {
    return this.http.put<MyLearning>(`${this.url}/learning/${assignmentId}/steps/${stepId}`, { done });
  }
}
