import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ProjectService } from '../../../../core/services/project.service';
import { ToastService } from '../../../../core/services/toast.service';
import { JoinRequest, Project, ProjectStatus } from '../../../../core/models';
import { errorMessage } from '../../../../core/http-error';
import { StatusBadge, ViewState } from '../../../../shared/components/ui/ui';

/** Company Administrator: company projects plus the queue of pending join requests. */
@Component({
  selector: 'app-project-list',
  imports: [DatePipe, FormsModule, RouterLink, StatusBadge, ViewState],
  templateUrl: './project-list.html',
  styleUrl: './project-list.css'
})
export class ProjectList implements OnInit {
  private projectsApi = inject(ProjectService);
  private toast = inject(ToastService);

  protected projects = signal<Project[]>([]);
  protected pending = signal<JoinRequest[]>([]);
  protected loading = signal(true);
  protected error = signal<string | null>(null);
  protected statusFilter = signal<ProjectStatus | ''>('');
  protected busy = signal<number | null>(null);

  protected filtered = computed(() =>
    this.projects().filter(p => !this.statusFilter() || p.status === this.statusFilter()));

  protected pendingCount = computed(() => {
    const counts = new Map<number, number>();
    this.pending().forEach(r => counts.set(r.projectId, (counts.get(r.projectId) ?? 0) + 1));
    return counts;
  });

  ngOnInit(): void {
    forkJoin({ projects: this.projectsApi.list(), pending: this.projectsApi.requests('PENDING') }).subscribe({
      next: ({ projects, pending }) => { this.projects.set(projects); this.pending.set(pending); this.loading.set(false); },
      error: e => { this.error.set(errorMessage(e)); this.loading.set(false); },
    });
  }

  decide(r: JoinRequest, approve: boolean): void {
    this.busy.set(r.id);
    const call = approve ? this.projectsApi.approve(r.id) : this.projectsApi.reject(r.id);
    call.subscribe({
      next: () => {
        this.pending.update(list => list.filter(x => x.id !== r.id));
        this.busy.set(null);
        this.toast.success(`${r.userFullName} ${approve ? 'added to' : 'not added to'} ${r.projectName}`);
      },
      error: e => { this.busy.set(null); this.toast.error(errorMessage(e)); },
    });
  }
}
