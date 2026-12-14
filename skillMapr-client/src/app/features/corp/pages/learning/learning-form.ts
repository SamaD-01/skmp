import { Component, OnInit, inject, signal } from '@angular/core';
import { FormArray, FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { LearningService } from '../../../../core/services/learning.service';
import { SkillsService } from '../../../../core/services/skills.service';
import { ToastService } from '../../../../core/services/toast.service';
import { Skill } from '../../../../core/models';
import { errorMessage } from '../../../../core/http-error';

const WEB_URL = /^https?:\/\/\S+$/;

/** Create/edit a learning path. Keeping a step keeps collaborators' progress on it. */
@Component({
  selector: 'app-learning-form',
  imports: [ReactiveFormsModule, RouterLink],
  template: `
  <div class="mx-auto max-w-3xl space-y-6">
    <div>
      <a routerLink="/corp/learning" class="text-sm text-gray-400 hover:text-white">← Learning paths</a>
      <h1 class="page-title mt-2">{{ editId() ? 'Edit learning path' : 'New learning path' }}</h1>
      @if (editId()) { <p class="page-subtitle">Removing a step removes collaborators' progress on it. Adding a step re-opens completed assignments.</p> }
    </div>
    <form class="card space-y-5" [formGroup]="form" (ngSubmit)="submit()" novalidate>
      @if (error()) { <div class="alert-error">{{ error() }}</div> }
      <div>
        <label class="label" for="title">Title</label>
        <input id="title" class="input" formControlName="title" maxlength="150" />
        @if (form.controls.title.invalid && form.controls.title.touched) { <p class="field-error">A title is required.</p> }
      </div>
      <div>
        <label class="label" for="description">Description</label>
        <textarea id="description" rows="3" class="input" formControlName="description"></textarea>
      </div>
      <div>
        <label class="label" for="target">Target skill (optional)</label>
        <select id="target" class="input" formControlName="targetSkillId">
          <option [ngValue]="null">None</option>
          @for (s of catalogue(); track s.id) { <option [ngValue]="s.id">{{ s.name }}</option> }
        </select>
      </div>

      <fieldset class="space-y-3">
        <legend class="label">Steps (in order)</legend>
        @for (step of steps.controls; track step; let i = $index, first = $first, last = $last) {
          <div class="rounded-xl border border-gray-800 p-4" [formGroup]="asGroup(step)">
            <div class="flex items-center justify-between">
              <span class="text-sm font-medium text-gray-300">Step {{ i + 1 }}</span>
              <div class="flex gap-1">
                <button type="button" class="btn-ghost px-2" [disabled]="first" (click)="move(i, -1)" aria-label="Move up">↑</button>
                <button type="button" class="btn-ghost px-2" [disabled]="last" (click)="move(i, 1)" aria-label="Move down">↓</button>
                <button type="button" class="btn-ghost px-2" [disabled]="steps.length === 1" (click)="steps.removeAt(i)" aria-label="Remove step">✕</button>
              </div>
            </div>
            <div class="mt-3 grid gap-3 sm:grid-cols-2">
              <div>
                <label class="label" [for]="'st' + i">Title</label>
                <input class="input" [id]="'st' + i" formControlName="title" maxlength="200" />
              </div>
              <div>
                <label class="label" [for]="'su' + i">Link (optional)</label>
                <input class="input" [id]="'su' + i" formControlName="url" placeholder="https://…" />
                @if (asGroup(step).controls['url'].invalid) { <p class="field-error">Use a link starting with http:// or https://</p> }
              </div>
            </div>
          </div>
        }
        <button type="button" class="btn-secondary" (click)="addStep()">Add step</button>
      </fieldset>

      <div class="flex justify-end gap-3">
        <a [routerLink]="editId() ? ['/corp/learning', editId()] : ['/corp/learning']" class="btn-secondary">Cancel</a>
        <button type="submit" class="btn-primary" [disabled]="saving()">{{ saving() ? 'Saving…' : 'Save path' }}</button>
      </div>
    </form>
  </div>`,
})
export class LearningForm implements OnInit {
  private fb = inject(FormBuilder);
  private learning = inject(LearningService);
  private skillsApi = inject(SkillsService);
  private toast = inject(ToastService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);

  protected editId = signal<number | null>(null);
  protected catalogue = signal<Skill[]>([]);
  protected saving = signal(false);
  protected error = signal<string | null>(null);

  protected form = this.fb.group({
    title: ['', [Validators.required, Validators.maxLength(150)]],
    description: [''],
    targetSkillId: [null as number | null],
    steps: this.fb.array<FormGroup>([]),
  });

  get steps(): FormArray<FormGroup> {
    return this.form.controls.steps;
  }

  asGroup(c: unknown): FormGroup {
    return c as FormGroup;
  }

  ngOnInit(): void {
    this.skillsApi.catalogue().subscribe({ next: s => this.catalogue.set(s), error: () => this.catalogue.set([]) });
    const id = this.route.snapshot.paramMap.get('id');
    if (!id) {
      this.addStep();
      return;
    }
    this.editId.set(Number(id));
    this.learning.get(Number(id)).subscribe({
      next: p => {
        this.form.patchValue({ title: p.title, description: p.description ?? '', targetSkillId: p.targetSkillId });
        p.steps.forEach(s => this.addStep(s.id, s.title, s.url ?? ''));
      },
      error: e => this.error.set(errorMessage(e)),
    });
  }

  addStep(id: number | null = null, title = '', url = ''): void {
    this.steps.push(this.fb.group({
      id: [id],
      title: [title, [Validators.required, Validators.maxLength(200)]],
      url: [url, [Validators.pattern(WEB_URL), Validators.maxLength(1000)]],
    }));
  }

  move(i: number, delta: number): void {
    const ctrl = this.steps.at(i);
    this.steps.removeAt(i);
    this.steps.insert(i + delta, ctrl);
  }

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.error.set('Every step needs a title, and links must start with http:// or https://.');
      return;
    }
    const v = this.form.getRawValue();
    const body = {
      title: (v.title ?? '').trim(),
      description: (v.description ?? '').trim() || null,
      targetSkillId: v.targetSkillId,
      steps: v.steps.map((s: any) => ({ id: s.id, title: s.title.trim(), url: (s.url ?? '').trim() || null })),
    };
    this.saving.set(true);
    this.error.set(null);
    const id = this.editId();
    (id ? this.learning.update(id, body) : this.learning.create(body)).subscribe({
      next: p => { this.toast.success(id ? 'Learning path updated' : 'Learning path created'); this.router.navigate(['/corp/learning', p.id]); },
      error: e => { this.error.set(errorMessage(e)); this.saving.set(false); },
    });
  }
}
