import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_URL } from '../api.config';
import { LearningAssignment, LearningPath, LearningPathRequest } from '../models';

/** Company Administrator: learning paths and their assignment. */
@Injectable({ providedIn: 'root' })
export class LearningService {
  private http = inject(HttpClient);
  private url = `${API_URL}/learning-paths`;

  list(): Observable<LearningPath[]> {
    return this.http.get<LearningPath[]>(this.url);
  }

  get(id: number): Observable<LearningPath> {
    return this.http.get<LearningPath>(`${this.url}/${id}`);
  }

  create(body: LearningPathRequest): Observable<LearningPath> {
    return this.http.post<LearningPath>(this.url, body);
  }

  update(id: number, body: LearningPathRequest): Observable<LearningPath> {
    return this.http.put<LearningPath>(`${this.url}/${id}`, body);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }

  assignments(id: number): Observable<LearningAssignment[]> {
    return this.http.get<LearningAssignment[]>(`${this.url}/${id}/assignments`);
  }

  assign(id: number, userIds: number[], dueDate: string | null): Observable<LearningAssignment[]> {
    return this.http.post<LearningAssignment[]>(`${this.url}/${id}/assignments`, { userIds, dueDate });
  }

  unassign(id: number, userId: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}/assignments/${userId}`);
  }
}
