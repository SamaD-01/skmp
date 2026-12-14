import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MyService } from '../../core/services/my.service';
import { ToastService } from '../../core/services/toast.service';
import { MyLearning } from '../../core/models';
import { errorMessage } from '../../core/http-error';
import { ProgressBar, StatusBadge, ViewState } from '../../shared/components/ui/ui';

/** Collaborator: assigned learning paths; tick steps as done. */
@Component({
  selector: 'app-my-learning',
  imports: [DatePipe, ProgressBar, StatusBadge, ViewState],
  template: `
  <div class="mx-auto max-w-4xl space-y-6">
    <div>
      <h1 class="page-title">Learning</h1>
      <p class="page-subtitle">Tick each step when you finish it. Completing a path does not change your skill status.</p>
    </div>
    <app-state [loading]="loading()" [error]="error()" [empty]="paths().length === 0" emptyText="No learning paths assigned to you yet.">
      <div class="space-y-4">
        @for (l of paths(); track l.assignmentId) {
          <article class="card space-y-4">
            <div class="flex flex-col gap-2 sm:flex-row sm:items-start sm:justify-between">
              <div>
                <h2 class="text-lg font-semibold text-white">{{ l.title }}</h2>
                <p class="text-sm text-gray-400">@if (l.targetSkillName) { Target skill: {{ l.targetSkillName }} · }
                  {{ l.dueDate ? 'Due ' + (l.dueDate | date:'mediumDate') : 'No due date' }}</p>
              </div>
              <app-status [status]="l.completedAt ? 'COMPLETED' : (l.overdue ? 'OVERDUE' : 'IN_PROGRESS')" />
            </div>
            @if (l.description) { <p class="whitespace-pre-line text-sm text-gray-300">{{ l.description }}</p> }
            <div class="flex items-center gap-3"><app-progress [value]="l.progressPercent" /><span class="w-28 text-xs text-gray-400">{{ l.completedSteps }}/{{ l.totalSteps }} · {{ l.progressPercent }}%</span></div>
            <ol class="space-y-2">
              @for (s of l.steps; track s.id; let i = $index) {
                <li class="flex items-start gap-3 rounded-lg border border-gray-800 px-3 py-2">
                  <input type="checkbox" class="mt-1 accent-purple-500" [id]="'s' + s.id" [checked]="s.done"
                         [disabled]="busy() === s.id" (change)="toggle(l, s.id, !s.done)" />
                  <label [for]="'s' + s.id" class="flex-1 text-sm" [class.text-gray-500]="s.done" [class.line-through]="s.done" [class.text-gray-200]="!s.done">
                    {{ i + 1 }}. {{ s.title }}
                  </label>
                  @if (s.url) { <a [href]="s.url" target="_blank" rel="noopener noreferrer" class="text-sm text-purple-300 underline">Open</a> }
                </li>
              }
            </ol>
          </article>
        }
      </div>
    </app-state>
  </div>`,
})
export class MyLearningPage implements OnInit {
  private api = inject(MyService);
  private toast = inject(ToastService);
  protected paths = signal<MyLearning[]>([]);
  protected loading = signal(true);
  protected error = signal<string | null>(null);
  protected busy = signal<number | null>(null);

  ngOnInit(): void {
    this.api.learning().subscribe({
      next: p => { this.paths.set(p); this.loading.set(false); },
      error: e => { this.error.set(errorMessage(e)); this.loading.set(false); },
    });
  }

  toggle(l: MyLearning, stepId: number, done: boolean): void {
    this.busy.set(stepId);
    this.api.setStep(l.assignmentId, stepId, done).subscribe({
      next: updated => {
        this.paths.update(list => list.map(x => x.assignmentId === updated.assignmentId ? updated : x));
        this.busy.set(null);
        if (updated.completedAt && !l.completedAt) this.toast.success(`You completed “${updated.title}”`);
      },
      error: e => { this.busy.set(null); this.toast.error(errorMessage(e)); },
    });
  }
}
