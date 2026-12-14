import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { LearningService } from '../../../../core/services/learning.service';
import { UsersService } from '../../../../core/services/users.service';
import { ToastService } from '../../../../core/services/toast.service';
import { AppUser, LearningAssignment, LearningPath } from '../../../../core/models';
import { errorMessage } from '../../../../core/http-error';
import { ProgressBar, StatusBadge, ViewState } from '../../../../shared/components/ui/ui';

/** Company Administrator: a learning path, who it is assigned to and their progress. */
@Component({
  selector: 'app-learning-detail',
  imports: [DatePipe, FormsModule, RouterLink, ProgressBar, StatusBadge, ViewState],
  template: `
  <div class="mx-auto max-w-6xl space-y-6">
    <a routerLink="/corp/learning" class="text-sm text-gray-400 hover:text-white">← Learning paths</a>
    <app-state [loading]="loading()" [error]="error()">
      @if (path(); as p) {
        <div class="card space-y-4">
          <div class="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
            <div>
              <h1 class="page-title">{{ p.title }}</h1>
              @if (p.targetSkillName) { <p class="mt-1 text-sm text-purple-300">Target skill: {{ p.targetSkillName }}</p> }
            </div>
            <div class="flex gap-2">
              <a [routerLink]="['/corp/learning', p.id, 'edit']" class="btn-secondary">Edit</a>
              <button type="button" class="btn-danger" (click)="remove(p)">Delete</button>
            </div>
          </div>
          @if (p.description) { <p class="whitespace-pre-line text-gray-300">{{ p.description }}</p> }
          <ol class="list-decimal space-y-1 pl-5 text-sm text-gray-200">
            @for (s of p.steps; track s.id) {
              <li>{{ s.title }} @if (s.url) { — <a [href]="s.url" target="_blank" rel="noopener noreferrer" class="text-purple-300 underline">link</a> }</li>
            }
          </ol>
        </div>

        <section class="card space-y-4">
          <h2 class="text-lg font-semibold text-white">Assigned collaborators ({{ assignments().length }})</h2>
          <form class="grid gap-3 rounded-xl border border-gray-800 p-4 sm:grid-cols-[1fr_auto_auto] sm:items-end" (ngSubmit)="assign()">
            <div>
              <span class="label">Assign to</span>
              <div class="flex max-h-40 flex-wrap gap-2 overflow-y-auto">
                @for (u of assignable(); track u.id) {
                  <label class="flex items-center gap-2 rounded-lg border border-gray-800 px-3 py-1.5 text-sm text-gray-200">
                    <input type="checkbox" class="accent-purple-500" [checked]="chosen().has(u.id)" (change)="toggle(u.id)" /> {{ u.fullName }}
                  </label>
                }
                @if (assignable().length === 0) { <span class="text-sm text-gray-500">Every active collaborator is already assigned.</span> }
              </div>
            </div>
            <div>
              <label class="label" for="due">Due date (optional)</label>
              <input id="due" name="due" type="date" class="input" [(ngModel)]="dueDate" />
            </div>
            <button type="submit" class="btn-primary" [disabled]="chosen().size === 0 || busy()">Assign</button>
          </form>

          @if (assignments().length === 0) {
            <p class="text-sm text-gray-400">Not assigned to anyone yet.</p>
          } @else {
            <div class="overflow-x-auto">
              <table class="table">
                <thead><tr><th>Collaborator</th><th class="w-1/3">Progress</th><th>Due</th><th>Status</th><th></th></tr></thead>
                <tbody>
                  @for (a of assignments(); track a.id) {
                    <tr>
                      <td class="font-medium text-white">{{ a.userFullName }}</td>
                      <td><div class="flex items-center gap-3"><app-progress [value]="a.progressPercent" /><span class="w-24 text-xs text-gray-400">{{ a.completedSteps }}/{{ a.totalSteps }} · {{ a.progressPercent }}%</span></div></td>
                      <td class="text-gray-400">{{ a.dueDate ? (a.dueDate | date:'mediumDate') : '—' }}</td>
                      <td><app-status [status]="a.completedAt ? 'COMPLETED' : (a.overdue ? 'OVERDUE' : 'IN_PROGRESS')" /></td>
                      <td class="text-right"><button type="button" class="btn-ghost" (click)="unassign(a)">Unassign</button></td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          }
        </section>
      }
    </app-state>
  </div>`,
})
export class LearningDetail implements OnInit {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private learning = inject(LearningService);
  private usersApi = inject(UsersService);
  private toast = inject(ToastService);

  protected path = signal<LearningPath | null>(null);
  protected assignments = signal<LearningAssignment[]>([]);
  protected people = signal<AppUser[]>([]);
  protected chosen = signal<Set<number>>(new Set());
  protected loading = signal(true);
  protected error = signal<string | null>(null);
  protected busy = signal(false);
  protected dueDate = '';
  private id = 0;

  protected assignable = computed(() => {
    const assigned = new Set(this.assignments().map(a => a.userId));
    return this.people().filter(u => u.role === 'USER' && u.active && !assigned.has(u.id));
  });

  ngOnInit(): void {
    this.id = Number(this.route.snapshot.paramMap.get('id'));
    forkJoin({ path: this.learning.get(this.id), assignments: this.learning.assignments(this.id) }).subscribe({
      next: r => { this.path.set(r.path); this.assignments.set(r.assignments); this.loading.set(false); },
      error: e => { this.error.set(errorMessage(e)); this.loading.set(false); },
    });
    this.usersApi.list().subscribe({ next: u => this.people.set(u), error: () => this.people.set([]) });
  }

  toggle(id: number): void {
    this.chosen.update(s => { const n = new Set(s); n.has(id) ? n.delete(id) : n.add(id); return n; });
  }

  assign(): void {
    this.busy.set(true);
    this.learning.assign(this.id, [...this.chosen()], this.dueDate || null).subscribe({
      next: list => { this.assignments.set(list); this.chosen.set(new Set()); this.busy.set(false); this.toast.success('Learning path assigned'); },
      error: e => { this.busy.set(false); this.toast.error(errorMessage(e)); },
    });
  }

  unassign(a: LearningAssignment): void {
    if (!confirm(`Unassign ${a.userFullName}? Their progress on this path is deleted.`)) return;
    this.learning.unassign(this.id, a.userId).subscribe({
      next: () => { this.assignments.update(l => l.filter(x => x.id !== a.id)); this.toast.success('Unassigned'); },
      error: e => this.toast.error(errorMessage(e)),
    });
  }

  remove(p: LearningPath): void {
    if (!confirm(`Delete “${p.title}”? All assignments and progress are deleted too.`)) return;
    this.learning.delete(p.id).subscribe({
      next: () => { this.toast.success('Learning path deleted'); this.router.navigate(['/corp/learning']); },
      error: e => this.toast.error(errorMessage(e)),
    });
  }
}
