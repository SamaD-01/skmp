import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ProjectService } from '../../../../core/services/project.service';
import { UsersService } from '../../../../core/services/users.service';
import { ToastService } from '../../../../core/services/toast.service';
import { AppUser, JoinRequest, Project, ProjectAssignment } from '../../../../core/models';
import { errorMessage } from '../../../../core/http-error';
import { StatusBadge, ViewState } from '../../../../shared/components/ui/ui';

/** Company Administrator: one project, its join requests and its team. */
@Component({
  selector: 'app-project-detail',
  imports: [DatePipe, FormsModule, RouterLink, StatusBadge, ViewState],
  templateUrl: './project-detail.html',
})
export class ProjectDetail implements OnInit {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private projects = inject(ProjectService);
  private usersApi = inject(UsersService);
  private toast = inject(ToastService);

  protected project = signal<Project | null>(null);
  protected requests = signal<JoinRequest[]>([]);
  protected team = signal<ProjectAssignment[]>([]);
  protected people = signal<AppUser[]>([]);
  protected loading = signal(true);
  protected error = signal<string | null>(null);
  protected busy = signal(false);
  protected assignUserId: number | null = null;

  protected pending = computed(() => this.requests().filter(r => r.status === 'PENDING'));
  protected history = computed(() => this.requests().filter(r => r.status !== 'PENDING'));
  protected assignable = computed(() => {
    const inTeam = new Set(this.team().map(a => a.userId));
    return this.people().filter(p => p.active && !inTeam.has(p.id));
  });

  private id = 0;

  ngOnInit(): void {
    this.id = Number(this.route.snapshot.paramMap.get('id'));
    forkJoin({
      project: this.projects.get(this.id),
      requests: this.projects.projectRequests(this.id),
      team: this.projects.assignments(this.id),
    }).subscribe({
      next: r => { this.project.set(r.project); this.requests.set(r.requests); this.team.set(r.team); this.loading.set(false); },
      error: e => { this.error.set(errorMessage(e)); this.loading.set(false); },
    });
    this.usersApi.list().subscribe({ next: u => this.people.set(u), error: () => this.people.set([]) });
  }

  private reloadStaffing(): void {
    forkJoin({ requests: this.projects.projectRequests(this.id), team: this.projects.assignments(this.id) })
      .subscribe(r => { this.requests.set(r.requests); this.team.set(r.team); });
  }

  decide(r: JoinRequest, approve: boolean): void {
    let reason: string | null = null;
    if (!approve) {
      const answer = prompt(`Reason for declining ${r.userFullName}'s request (optional):`, '');
      if (answer === null) return;
      reason = answer.trim() || null;
    }
    this.busy.set(true);
    (approve ? this.projects.approve(r.id) : this.projects.reject(r.id, reason)).subscribe({
      next: () => { this.busy.set(false); this.toast.success(approve ? `${r.userFullName} joined the team` : 'Request declined'); this.reloadStaffing(); },
      error: e => { this.busy.set(false); this.toast.error(errorMessage(e)); },
    });
  }

  assign(): void {
    if (!this.assignUserId) return;
    this.busy.set(true);
    this.projects.assign(this.id, Number(this.assignUserId)).subscribe({
      next: a => { this.busy.set(false); this.assignUserId = null; this.toast.success(`${a.userFullName} assigned`); this.reloadStaffing(); },
      error: e => { this.busy.set(false); this.toast.error(errorMessage(e)); },
    });
  }

  unassign(a: ProjectAssignment): void {
    if (!confirm(`Remove ${a.userFullName} from this project?`)) return;
    this.projects.unassign(this.id, a.userId).subscribe({
      next: () => { this.toast.success(`${a.userFullName} removed`); this.reloadStaffing(); },
      error: e => this.toast.error(errorMessage(e)),
    });
  }

  remove(p: Project): void {
    if (!confirm(`Delete “${p.name}”? Its join requests and team assignments are deleted too.`)) return;
    this.projects.delete(p.id).subscribe({
      next: () => { this.toast.success('Project deleted'); this.router.navigate(['/corp/projects']); },
      error: e => this.toast.error(errorMessage(e)),
    });
  }
}
