import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { MyService } from '../../core/services/my.service';
import { ToastService } from '../../core/services/toast.service';
import { CollaboratorProject, JoinRequest } from '../../core/models';
import { errorMessage } from '../../core/http-error';
import { StatusBadge, ViewState } from '../../shared/components/ui/ui';

/** Collaborator: open projects of the company, own assignments and join requests. */
@Component({
  selector: 'app-my-projects',
  imports: [DatePipe, FormsModule, StatusBadge, ViewState],
  template: `
  <div class="mx-auto max-w-6xl space-y-6">
    <div>
      <h1 class="page-title">Projects</h1>
      <p class="page-subtitle">Ask to join an open project; your administrator approves or declines the request.</p>
    </div>
    <app-state [loading]="loading()" [error]="error()">
      @if (mine().length > 0) {
        <section>
          <h2 class="mb-3 text-lg font-semibold text-white">My projects</h2>
          <div class="grid gap-4 md:grid-cols-2">
            @for (cp of mine(); track cp.project.id) {
              <article class="card">
                <div class="flex items-center justify-between gap-3"><h3 class="text-lg font-semibold text-white">{{ cp.project.name }}</h3><app-status [status]="cp.project.status" /></div>
                <p class="mt-1 text-sm text-gray-400">Member since {{ cp.assignedAt | date:'mediumDate' }}</p>
                @if (cp.project.description) { <p class="mt-3 line-clamp-3 text-sm text-gray-300">{{ cp.project.description }}</p> }
              </article>
            }
          </div>
        </section>
      }

      <section class="mt-6">
        <h2 class="mb-3 text-lg font-semibold text-white">Open projects</h2>
        @if (open().length === 0) {
          <div class="empty">No open projects right now.</div>
        } @else {
          <div class="grid gap-4 md:grid-cols-2">
            @for (cp of open(); track cp.project.id) {
              <article class="card space-y-3">
                <div class="flex items-center justify-between gap-3">
                  <h3 class="text-lg font-semibold text-white">{{ cp.project.name }}</h3>
                  @if (cp.myRequestStatus) { <app-status [status]="cp.myRequestStatus" /> }
                </div>
                <p class="text-sm text-gray-400">{{ cp.project.startDate ? ('Starts ' + (cp.project.startDate | date:'mediumDate')) : 'No start date' }}@if (cp.project.endDate) { · ends {{ cp.project.endDate | date:'mediumDate' }} }</p>
                @if (cp.project.description) { <p class="text-sm text-gray-300">{{ cp.project.description }}</p> }
                @if (cp.project.requiredSkills?.length) {
                  <div class="flex flex-wrap gap-2">@for (s of cp.project.requiredSkills; track s.id) { <span class="badge bg-gray-800 text-gray-200">{{ s.name }}</span> }</div>
                }
                @if (cp.myPendingRequestId) {
                  <button type="button" class="btn-secondary" [disabled]="busy()" (click)="withdraw(cp)">Withdraw request</button>
                } @else if (asking() === cp.project.id) {
                  <form class="space-y-2" (ngSubmit)="request(cp)">
                    <label class="label" [for]="'msg' + cp.project.id">Message to the administrator (optional)</label>
                    <textarea class="input" rows="2" maxlength="1000" [id]="'msg' + cp.project.id" name="msg" [(ngModel)]="message"></textarea>
                    <div class="flex gap-2"><button type="submit" class="btn-primary" [disabled]="busy()">Send request</button>
                      <button type="button" class="btn-ghost" (click)="asking.set(null)">Cancel</button></div>
                  </form>
                } @else {
                  <button type="button" class="btn-primary" (click)="asking.set(cp.project.id); message = ''">Request to join</button>
                }
                @if (cp.myRequestStatus === 'REJECTED') { <p class="text-xs text-gray-500">Your last request was declined; you can ask again.</p> }
              </article>
            }
          </div>
        }
      </section>

      @if (requests().length > 0) {
        <section class="card mt-6">
          <h2 class="text-lg font-semibold text-white">My requests</h2>
          <ul class="mt-4 divide-y divide-gray-800 text-sm">
            @for (r of requests(); track r.id) {
              <li class="flex flex-wrap items-center gap-3 py-2">
                <span class="font-medium text-gray-200">{{ r.projectName }}</span><app-status [status]="r.status" />
                <span class="text-gray-500">{{ r.createdAt | date:'mediumDate' }}</span>
                @if (r.decisionReason) { <span class="text-gray-400">— {{ r.decisionReason }}</span> }
              </li>
            }
          </ul>
        </section>
      }
    </app-state>
  </div>`,
})
export class MyProjects implements OnInit {
  private api = inject(MyService);
  private toast = inject(ToastService);
  protected projects = signal<CollaboratorProject[]>([]);
  protected requests = signal<JoinRequest[]>([]);
  protected loading = signal(true);
  protected error = signal<string | null>(null);
  protected busy = signal(false);
  protected asking = signal<number | null>(null);
  protected message = '';

  protected mine = computed(() => this.projects().filter(p => p.assigned));
  protected open = computed(() => this.projects().filter(p => !p.assigned && p.project.status === 'OPEN'));

  ngOnInit(): void {
    this.load();
  }

  private load(): void {
    forkJoin({ projects: this.api.projects(), requests: this.api.requests() }).subscribe({
      next: r => { this.projects.set(r.projects); this.requests.set(r.requests); this.loading.set(false); },
      error: e => { this.error.set(errorMessage(e)); this.loading.set(false); },
    });
  }

  request(cp: CollaboratorProject): void {
    this.busy.set(true);
    this.api.requestToJoin(cp.project.id, this.message.trim() || null).subscribe({
      next: () => { this.busy.set(false); this.asking.set(null); this.toast.success('Request sent'); this.load(); },
      error: e => { this.busy.set(false); this.toast.error(errorMessage(e)); },
    });
  }

  withdraw(cp: CollaboratorProject): void {
    this.busy.set(true);
    this.api.withdraw(cp.myPendingRequestId!).subscribe({
      next: () => { this.busy.set(false); this.toast.success('Request withdrawn'); this.load(); },
      error: e => { this.busy.set(false); this.toast.error(errorMessage(e)); },
    });
  }
}
