import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, TitleCasePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { SkillsService } from '../../core/services/skills.service';
import { ToastService } from '../../core/services/toast.service';
import { Level, Skill, SkillDeclaration } from '../../core/models';
import { errorMessage } from '../../core/http-error';
import { StatusBadge, ViewState } from '../../shared/components/ui/ui';

/**
 * Collaborator: declare skills from the catalogue. New and edited declarations are pending until
 * a company administrator reviews them; only approved ones count as certified.
 */
@Component({
  selector: 'app-my-skills',
  imports: [DatePipe, TitleCasePipe, ReactiveFormsModule, StatusBadge, ViewState],
  template: `
  <div class="mx-auto max-w-5xl space-y-6">
    <div>
      <h1 class="page-title">My skills</h1>
      <p class="page-subtitle">Declared skills are reviewed by your company administrator. Editing a skill sends it back for review.</p>
    </div>

    <form class="card space-y-4" [formGroup]="form" (ngSubmit)="submit()" novalidate>
      <h2 class="text-lg font-semibold text-white">{{ editing() ? 'Edit declaration' : 'Declare a skill' }}</h2>
      @if (formError()) { <div class="alert-error">{{ formError() }}</div> }
      <div class="grid gap-4 sm:grid-cols-3">
        <div>
          <label class="label" for="skill">Skill</label>
          <select id="skill" class="input" formControlName="skillId">
            <option [ngValue]="null">Choose…</option>
            @for (s of available(); track s.id) { <option [ngValue]="s.id">{{ s.name }}</option> }
          </select>
        </div>
        <div>
          <label class="label" for="level">Level</label>
          <select id="level" class="input" formControlName="level">
            @for (l of levels; track l) { <option [value]="l">{{ l | titlecase }}</option> }
          </select>
        </div>
        <div>
          <label class="label" for="years">Years of experience</label>
          <input id="years" type="number" min="0" max="70" class="input" formControlName="yearsOfExperience" />
        </div>
      </div>
      <div>
        <label class="label" for="desc">Evidence or context (optional)</label>
        <textarea id="desc" rows="2" maxlength="2000" class="input" formControlName="description" placeholder="Projects, certifications, links…"></textarea>
      </div>
      <div class="flex justify-end gap-3">
        @if (editing()) { <button type="button" class="btn-secondary" (click)="cancelEdit()">Cancel</button> }
        <button type="submit" class="btn-primary" [disabled]="form.invalid || saving()">{{ editing() ? 'Save and resubmit' : 'Submit for review' }}</button>
      </div>
    </form>

    <app-state [loading]="loading()" [error]="error()" [empty]="mine().length === 0" emptyText="You have not declared any skills yet.">
      <ul class="space-y-3">
        @for (d of mine(); track d.id) {
          <li class="card flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
            <div class="space-y-1">
              <div class="flex items-center gap-3"><span class="text-lg font-semibold text-white">{{ d.skillName }}</span><app-status [status]="d.status" /></div>
              <p class="text-sm text-gray-400">{{ d.level | titlecase }} · {{ d.yearsOfExperience }} yr
                @if (d.reviewedByName) { · reviewed by {{ d.reviewedByName }} on {{ d.reviewedAt | date:'mediumDate' }} }</p>
              @if (d.status === 'REJECTED' && d.rejectionReason) { <p class="text-sm text-red-300">Reason: {{ d.rejectionReason }}</p> }
            </div>
            <div class="flex gap-2">
              <button type="button" class="btn-secondary" (click)="edit(d)">Edit</button>
              <button type="button" class="btn-ghost" (click)="remove(d)">Remove</button>
            </div>
          </li>
        }
      </ul>
    </app-state>
  </div>`,
})
export class MySkills implements OnInit {
  private fb = inject(FormBuilder);
  private skills = inject(SkillsService);
  private toast = inject(ToastService);

  protected readonly levels: Level[] = ['BEGINNER', 'INTERMEDIATE', 'ADVANCED', 'EXPERT'];
  protected catalogue = signal<Skill[]>([]);
  protected mine = signal<SkillDeclaration[]>([]);
  protected editing = signal<SkillDeclaration | null>(null);
  protected loading = signal(true);
  protected saving = signal(false);
  protected error = signal<string | null>(null);
  protected formError = signal<string | null>(null);

  /** Catalogue skills not yet declared (plus the one being edited). */
  protected available = computed(() => {
    const taken = new Set(this.mine().map(d => d.skillId));
    const current = this.editing()?.skillId;
    return this.catalogue().filter(s => !taken.has(s.id) || s.id === current);
  });

  protected form = this.fb.group({
    skillId: [null as number | null, Validators.required],
    level: ['BEGINNER' as Level, Validators.required],
    yearsOfExperience: [0, [Validators.required, Validators.min(0), Validators.max(70)]],
    description: ['', Validators.maxLength(2000)],
  });

  ngOnInit(): void {
    forkJoin({ catalogue: this.skills.catalogue(), mine: this.skills.mine() }).subscribe({
      next: r => { this.catalogue.set(r.catalogue); this.mine.set(r.mine); this.loading.set(false); },
      error: e => { this.error.set(errorMessage(e)); this.loading.set(false); },
    });
  }

  edit(d: SkillDeclaration): void {
    this.editing.set(d);
    this.form.setValue({ skillId: d.skillId, level: d.level, yearsOfExperience: d.yearsOfExperience, description: d.description ?? '' });
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  cancelEdit(): void {
    this.editing.set(null);
    this.form.reset({ skillId: null, level: 'BEGINNER', yearsOfExperience: 0, description: '' });
  }

  submit(): void {
    if (this.form.invalid) return;
    const v = this.form.getRawValue();
    const body = { skillId: v.skillId!, level: v.level!, yearsOfExperience: Number(v.yearsOfExperience), description: (v.description ?? '').trim() || null };
    const current = this.editing();
    this.saving.set(true);
    this.formError.set(null);
    (current ? this.skills.updateDeclaration(current.id, body) : this.skills.declare(body)).subscribe({
      next: saved => {
        this.mine.update(list => current ? list.map(x => x.id === saved.id ? saved : x) : [...list, saved]);
        this.toast.success(current ? 'Declaration updated and sent for review' : `${saved.skillName} submitted for review`);
        this.saving.set(false);
        this.cancelEdit();
      },
      error: e => { this.formError.set(errorMessage(e)); this.saving.set(false); },
    });
  }

  remove(d: SkillDeclaration): void {
    if (!confirm(`Remove ${d.skillName} from your skills?`)) return;
    this.skills.deleteDeclaration(d.id).subscribe({
      next: () => { this.mine.update(l => l.filter(x => x.id !== d.id)); this.toast.success('Skill removed'); },
      error: e => this.toast.error(errorMessage(e)),
    });
  }
}
