import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_URL } from '../api.config';
import { Skill, SkillDeclaration, SkillDeclarationRequest } from '../models';

/** Global skill catalogue + self-declared skills and their review. */
@Injectable({ providedIn: 'root' })
export class SkillsService {
  private http = inject(HttpClient);

  catalogue(): Observable<Skill[]> {
    return this.http.get<Skill[]>(`${API_URL}/skills`);
  }

  createSkill(body: { name: string; description?: string; category?: string }): Observable<Skill> {
    return this.http.post<Skill>(`${API_URL}/skills`, body);
  }

  deleteSkill(id: number): Observable<void> {
    return this.http.delete<void>(`${API_URL}/skills/${id}`);
  }

  mine(): Observable<SkillDeclaration[]> {
    return this.http.get<SkillDeclaration[]>(`${API_URL}/experiences/mine`);
  }

  declare(body: SkillDeclarationRequest): Observable<SkillDeclaration> {
    return this.http.post<SkillDeclaration>(`${API_URL}/experiences`, body);
  }

  updateDeclaration(id: number, body: SkillDeclarationRequest): Observable<SkillDeclaration> {
    return this.http.put<SkillDeclaration>(`${API_URL}/experiences/${id}`, body);
  }

  deleteDeclaration(id: number): Observable<void> {
    return this.http.delete<void>(`${API_URL}/experiences/${id}`);
  }

  ofUser(userId: number): Observable<SkillDeclaration[]> {
    return this.http.get<SkillDeclaration[]>(`${API_URL}/experiences/user/${userId}`);
  }

  pending(): Observable<SkillDeclaration[]> {
    return this.http.get<SkillDeclaration[]>(`${API_URL}/experiences/pending`);
  }

  approve(id: number): Observable<SkillDeclaration> {
    return this.http.post<SkillDeclaration>(`${API_URL}/experiences/${id}/approve`, {});
  }

  reject(id: number, reason: string | null): Observable<SkillDeclaration> {
    return this.http.post<SkillDeclaration>(`${API_URL}/experiences/${id}/reject`, { reason });
  }
}
