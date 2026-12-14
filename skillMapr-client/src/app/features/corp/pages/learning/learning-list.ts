import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LearningService } from '../../../../core/services/learning.service';
import { LearningPath } from '../../../../core/models';
import { errorMessage } from '../../../../core/http-error';
import { ViewState } from '../../../../shared/components/ui/ui';

@Component({
  selector: 'app-learning-list',
  imports: [RouterLink, ViewState],
  template: `
  <div class="mx-auto max-w-6xl space-y-6">
    <div class="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
      <div>
        <h1 class="page-title">Learning paths</h1>
        <p class="page-subtitle">Ordered steps you assign to collaborators. Progress = steps done ÷ total steps.</p>
      </div>
      <a routerLink="/corp/learning/new" class="btn-primary">New learning path</a>
    </div>
    <app-state [loading]="loading()" [error]="error()" [empty]="paths().length === 0" emptyText="No learning paths yet.">
      <div class="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
        @for (p of paths(); track p.id) {
          <a [routerLink]="['/corp/learning', p.id]" class="card block hover:border-purple-500/50">
            <h2 class="text-lg font-semibold text-white">{{ p.title }}</h2>
            @if (p.targetSkillName) { <p class="mt-1 text-xs text-purple-300">Target skill: {{ p.targetSkillName }}</p> }
            @if (p.description) { <p class="mt-2 line-clamp-2 text-sm text-gray-400">{{ p.description }}</p> }
            <p class="mt-4 text-sm text-gray-300">{{ p.steps.length }} steps · {{ p.assignedCount }} assigned · {{ p.completedCount }} completed</p>
          </a>
        }
      </div>
    </app-state>
  </div>`,
})
export class LearningList implements OnInit {
  private learning = inject(LearningService);
  protected paths = signal<LearningPath[]>([]);
  protected loading = signal(true);
  protected error = signal<string | null>(null);

  ngOnInit(): void {
    this.learning.list().subscribe({
      next: p => { this.paths.set(p); this.loading.set(false); },
      error: e => { this.error.set(errorMessage(e)); this.loading.set(false); },
    });
  }
}
