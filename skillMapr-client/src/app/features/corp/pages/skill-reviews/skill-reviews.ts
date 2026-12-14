import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe, TitleCasePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { SkillsService } from '../../../../core/services/skills.service';
import { ToastService } from '../../../../core/services/toast.service';
import { SkillDeclaration } from '../../../../core/models';
import { errorMessage } from '../../../../core/http-error';
import { ViewState } from '../../../../shared/components/ui/ui';

/**
 * Company Administrator review queue: approve or reject collaborators' self-declared skills.
 * Only approved skills count as certified. Own declarations cannot be reviewed (backend rule).
 */
@Component({
  selector: 'app-skill-reviews',
  imports: [DatePipe, TitleCasePipe, FormsModule, ViewState],
  template: `
  <div class="mx-auto max-w-5xl space-y-6">
    <div>
      <h1 class="page-title">Skill reviews</h1>
      <p class="page-subtitle">Self-declared skills stay pending until you approve or reject them. Oldest first.</p>
    </div>
    <app-state [loading]="loading()" [error]="error()" [empty]="queue().length === 0" emptyText="Nothing to review. New declarations will appear here.">
      <ul class="space-y-4">
        @for (d of queue(); track d.id) {
          <li class="card">
            <div class="flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
              <div class="space-y-1">
                <p class="text-lg font-semibold text-white">{{ d.skillName }} <span class="text-sm font-normal text-gray-400">· {{ d.level | titlecase }} · {{ d.yearsOfExperience }} yr</span></p>
                <p class="text-sm text-gray-300">{{ d.userFullName }} <span class="text-gray-500">· declared {{ d.updatedAt | date:'mediumDate' }}</span></p>
                @if (d.description) { <p class="mt-2 max-w-2xl whitespace-pre-line text-sm text-gray-400">{{ d.description }}</p> }
              </div>
              <div class="flex shrink-0 flex-wrap gap-2">
                <button type="button" class="btn-success" [disabled]="busy() === d.id" (click)="approve(d)">Approve</button>
                <button type="button" class="btn-secondary" [disabled]="busy() === d.id" (click)="rejecting.set(rejecting() === d.id ? null : d.id)">Reject…</button>
              </div>
            </div>
            @if (rejecting() === d.id) {
              <form class="mt-4 flex flex-col gap-3 sm:flex-row sm:items-end" (ngSubmit)="reject(d)">
                <div class="flex-1">
                  <label class="label" [for]="'reason' + d.id">Reason (optional, shown to the collaborator)</label>
                  <input class="input" [id]="'reason' + d.id" name="reason" maxlength="500" [(ngModel)]="reason" />
                </div>
                <button type="submit" class="btn-danger" [disabled]="busy() === d.id">Confirm rejection</button>
              </form>
            }
          </li>
        }
      </ul>
    </app-state>
  </div>`,
})
export class SkillReviews implements OnInit {
  private skills = inject(SkillsService);
  private toast = inject(ToastService);
  protected queue = signal<SkillDeclaration[]>([]);
  protected loading = signal(true);
  protected error = signal<string | null>(null);
  protected busy = signal<number | null>(null);
  protected rejecting = signal<number | null>(null);
  protected reason = '';

  ngOnInit(): void {
    this.skills.pending().subscribe({
      next: q => { this.queue.set(q); this.loading.set(false); },
      error: e => { this.error.set(errorMessage(e)); this.loading.set(false); },
    });
  }

  approve(d: SkillDeclaration): void {
    this.busy.set(d.id);
    this.skills.approve(d.id).subscribe({
      next: () => this.done(d, `${d.skillName} approved for ${d.userFullName}`),
      error: e => { this.busy.set(null); this.toast.error(errorMessage(e)); },
    });
  }

  reject(d: SkillDeclaration): void {
    this.busy.set(d.id);
    this.skills.reject(d.id, this.reason.trim() || null).subscribe({
      next: () => this.done(d, `${d.skillName} rejected for ${d.userFullName}`),
      error: e => { this.busy.set(null); this.toast.error(errorMessage(e)); },
    });
  }

  private done(d: SkillDeclaration, text: string): void {
    this.queue.update(q => q.filter(x => x.id !== d.id));
    this.busy.set(null);
    this.rejecting.set(null);
    this.reason = '';
    this.toast.success(text);
  }
}
