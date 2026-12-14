import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { SkillsService } from '../../../../core/services/skills.service';
import { ToastService } from '../../../../core/services/toast.service';
import { Skill } from '../../../../core/models';
import { errorMessage } from '../../../../core/http-error';
import { ViewState } from '../../../../shared/components/ui/ui';

/** Platform administrator: the global skill catalogue shared by every company. */
@Component({
  selector: 'app-skill-catalogue',
  imports: [ReactiveFormsModule, ViewState],
  template: `
  <div class="mx-auto max-w-5xl space-y-6">
    <div>
      <h1 class="page-title">Skill catalogue</h1>
      <p class="page-subtitle">One catalogue for all companies. Collaborators declare skills from it; skills in use cannot be deleted.</p>
    </div>
    <form class="card grid gap-4 sm:grid-cols-[1fr_1fr_2fr_auto] sm:items-end" [formGroup]="form" (ngSubmit)="create()" novalidate>
      <div><label class="label" for="name">Name</label><input id="name" class="input" formControlName="name" maxlength="100" /></div>
      <div><label class="label" for="category">Category</label><input id="category" class="input" formControlName="category" maxlength="100" /></div>
      <div><label class="label" for="description">Description</label><input id="description" class="input" formControlName="description" /></div>
      <button type="submit" class="btn-primary" [disabled]="form.invalid || saving()">Add skill</button>
    </form>
    <div class="card space-y-4">
      <input class="input max-w-sm" placeholder="Filter skills" aria-label="Filter skills" (input)="filter.set($any($event.target).value)" />
      <app-state [loading]="loading()" [error]="error()" [empty]="shown().length === 0" emptyText="No skills in the catalogue.">
        <div class="overflow-x-auto">
          <table class="table">
            <thead><tr><th>Name</th><th>Category</th><th>Description</th><th></th></tr></thead>
            <tbody>
              @for (s of shown(); track s.id) {
                <tr>
                  <td class="font-medium text-white">{{ s.name }}</td>
                  <td class="text-gray-400">{{ s.category || '—' }}</td>
                  <td class="text-gray-400">{{ s.description || '—' }}</td>
                  <td class="text-right"><button type="button" class="btn-ghost" (click)="remove(s)">Delete</button></td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      </app-state>
    </div>
  </div>`,
})
export class SkillCatalogue implements OnInit {
  private skills = inject(SkillsService);
  private toast = inject(ToastService);
  private fb = inject(FormBuilder);
  protected all = signal<Skill[]>([]);
  protected filter = signal('');
  protected loading = signal(true);
  protected saving = signal(false);
  protected error = signal<string | null>(null);
  protected shown = computed(() => {
    const q = this.filter().trim().toLowerCase();
    return this.all().filter(s => !q || s.name.toLowerCase().includes(q) || (s.category ?? '').toLowerCase().includes(q));
  });
  protected form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(100)]],
    category: [''],
    description: [''],
  });

  ngOnInit(): void {
    this.skills.catalogue().subscribe({
      next: s => { this.all.set(s); this.loading.set(false); },
      error: e => { this.error.set(errorMessage(e)); this.loading.set(false); },
    });
  }

  create(): void {
    const v = this.form.getRawValue();
    this.saving.set(true);
    this.skills.createSkill({ name: v.name.trim(), category: v.category.trim() || undefined, description: v.description.trim() || undefined }).subscribe({
      next: s => {
        this.all.update(l => [...l, s].sort((a, b) => a.name.localeCompare(b.name)));
        this.form.reset();
        this.saving.set(false);
        this.toast.success(`${s.name} added to the catalogue`);
      },
      error: e => { this.saving.set(false); this.toast.error(errorMessage(e)); },
    });
  }

  remove(s: Skill): void {
    if (!confirm(`Delete ${s.name} from the catalogue?`)) return;
    this.skills.deleteSkill(s.id).subscribe({
      next: () => { this.all.update(l => l.filter(x => x.id !== s.id)); this.toast.success('Skill deleted'); },
      error: e => this.toast.error(errorMessage(e)),
    });
  }
}
