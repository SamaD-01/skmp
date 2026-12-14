import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ProjectService } from '../../../../core/services/project.service';
import { SkillsService } from '../../../../core/services/skills.service';
import { ToastService } from '../../../../core/services/toast.service';
import { ProjectStatus, Skill } from '../../../../core/models';
import { errorMessage } from '../../../../core/http-error';

/** Create or edit a company project (name, description, lifecycle status, dates, required skills). */
@Component({
  selector: 'app-project-form',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './project-form.html',
  styleUrl: './project-form.css'
})
export class ProjectForm implements OnInit {
  private fb = inject(FormBuilder);
  private projects = inject(ProjectService);
  private skillsApi = inject(SkillsService);
  private toast = inject(ToastService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);

  protected editId = signal<number | null>(null);
  protected catalogue = signal<Skill[]>([]);
  protected selected = signal<Set<number>>(new Set());
  protected saving = signal(false);
  protected error = signal<string | null>(null);

  protected form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(100)]],
    description: ['', [Validators.maxLength(2000)]],
    status: ['OPEN' as ProjectStatus, Validators.required],
    startDate: [''],
    endDate: [''],
  });

  ngOnInit(): void {
    this.skillsApi.catalogue().subscribe({ next: s => this.catalogue.set(s), error: () => this.catalogue.set([]) });
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.editId.set(Number(id));
      this.projects.get(Number(id)).subscribe({
        next: p => {
          this.form.patchValue({ name: p.name, description: p.description ?? '', status: p.status,
            startDate: p.startDate ?? '', endDate: p.endDate ?? '' });
          this.selected.set(new Set((p.requiredSkills ?? []).map(s => s.id)));
        },
        error: e => this.error.set(errorMessage(e)),
      });
    }
  }

  protected toggleSkill(id: number): void {
    this.selected.update(set => {
      const next = new Set(set);
      next.has(id) ? next.delete(id) : next.add(id);
      return next;
    });
  }

  protected get datesInvalid(): boolean {
    const { startDate, endDate } = this.form.getRawValue();
    return !!startDate && !!endDate && endDate < startDate;
  }

  submit(): void {
    if (this.form.invalid || this.datesInvalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    const body = {
      name: v.name.trim(),
      description: v.description.trim() || null,
      status: v.status,
      startDate: v.startDate || null,
      endDate: v.endDate || null,
      requiredSkillIds: [...this.selected()],
    };
    this.saving.set(true);
    this.error.set(null);
    const id = this.editId();
    (id ? this.projects.update(id, body) : this.projects.create(body)).subscribe({
      next: p => { this.toast.success(id ? 'Project updated' : 'Project created'); this.router.navigate(['/corp/projects', p.id]); },
      error: e => { this.error.set(errorMessage(e)); this.saving.set(false); },
    });
  }
}
