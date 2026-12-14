import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { DashboardService } from '../../core/services/dashboard.service';
import { MyDashboard } from '../../core/models';
import { errorMessage } from '../../core/http-error';
import { ProgressBar, StatCard, StatusBadge, ViewState } from '../../shared/components/ui/ui';

/** Collaborator dashboard: only the signed-in collaborator's own data. */
@Component({
  selector: 'app-me-dashboard',
  imports: [DatePipe, RouterLink, ProgressBar, StatCard, StatusBadge, ViewState],
  template: `
  <div class="mx-auto max-w-6xl space-y-8">
    <div>
      <h1 class="page-title">My dashboard</h1>
      <p class="page-subtitle">Your skills, projects and learning at a glance.</p>
    </div>
    <app-state [loading]="loading()" [error]="error()">
      @if (data(); as d) {
        <div class="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <app-stat label="Approved skills" [value]="d.approvedSkills" [hint]="d.pendingSkills + ' pending · ' + d.rejectedSkills + ' rejected'" />
          <app-stat label="My projects" [value]="d.assignedProjects" [hint]="d.pendingProjectRequests + ' request(s) pending'" />
          <app-stat label="Learning paths" [value]="d.learningAssigned" [hint]="d.learningCompleted + ' completed'" />
          <app-stat label="Overdue learning" [value]="d.learningOverdue" />
        </div>
        <div class="grid gap-6 lg:grid-cols-2">
          <section class="card">
            <div class="flex items-center justify-between"><h2 class="text-lg font-semibold text-white">Up next in learning</h2>
              <a routerLink="/me/learning" class="text-sm text-purple-300 hover:underline">All learning →</a></div>
            @if (d.upcomingLearning.length === 0) {
              <p class="mt-4 text-sm text-gray-400">Nothing in progress. Your administrator assigns learning paths.</p>
            } @else {
              <ul class="mt-4 space-y-4">
                @for (l of d.upcomingLearning; track l.assignmentId) {
                  <li>
                    <div class="flex items-center justify-between gap-3 text-sm">
                      <span class="font-medium text-white">{{ l.title }}</span>
                      @if (l.overdue) { <app-status status="OVERDUE" /> }
                      @else if (l.dueDate) { <span class="text-gray-400">due {{ l.dueDate | date:'mediumDate' }}</span> }
                    </div>
                    <div class="mt-2 flex items-center gap-3"><app-progress [value]="l.progressPercent" /><span class="text-xs text-gray-400">{{ l.progressPercent }}%</span></div>
                  </li>
                }
              </ul>
            }
          </section>
          <section class="card space-y-3">
            <h2 class="text-lg font-semibold text-white">Quick actions</h2>
            <a routerLink="/me/skills" class="btn-primary w-full">Declare a skill</a>
            <a routerLink="/me/projects" class="btn-secondary w-full">Browse open projects</a>
            @if (d.pendingSkills > 0) { <p class="text-sm text-gray-400">{{ d.pendingSkills }} skill declaration(s) are waiting for your administrator's review.</p> }
          </section>
        </div>
      }
    </app-state>
  </div>`,
})
export class MeDashboard implements OnInit {
  private dashboards = inject(DashboardService);
  protected data = signal<MyDashboard | null>(null);
  protected loading = signal(true);
  protected error = signal<string | null>(null);

  ngOnInit(): void {
    this.dashboards.me().subscribe({
      next: d => { this.data.set(d); this.loading.set(false); },
      error: e => { this.error.set(errorMessage(e)); this.loading.set(false); },
    });
  }
}
