import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { UsersService } from '../../../../core/services/users.service';
import { ToastService } from '../../../../core/services/toast.service';
import { errorMessage } from '../../../../core/http-error';

/**
 * Create a collaborator account (initial password set by the administrator, no e-mail flow) or
 * edit a collaborator's name/email. Company admins can only create collaborators (backend rule).
 */
@Component({
  selector: 'app-user-form',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './user-form.html',
  styleUrl: './user-form.css'
})
export class UserForm implements OnInit {
  private fb = inject(FormBuilder);
  private users = inject(UsersService);
  private toast = inject(ToastService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);

  protected editId = signal<number | null>(null);
  protected saving = signal(false);
  protected error = signal<string | null>(null);

  protected form = this.fb.nonNullable.group({
    fullName: ['', [Validators.required, Validators.maxLength(255)]],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(8)]],
  });

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.editId.set(Number(id));
      this.form.controls.password.clearValidators();
      this.form.controls.password.updateValueAndValidity();
      this.users.get(Number(id)).subscribe({
        next: u => this.form.patchValue({ fullName: u.fullName, email: u.email }),
        error: e => this.error.set(errorMessage(e)),
      });
    }
  }

  protected invalid(name: 'fullName' | 'email' | 'password'): boolean {
    const c = this.form.controls[name];
    return c.invalid && (c.touched || c.dirty);
  }

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.error.set(null);
    const v = this.form.getRawValue();
    const id = this.editId();
    const req = id
      ? this.users.update(id, { fullName: v.fullName, email: v.email })
      : this.users.create({ fullName: v.fullName, email: v.email, password: v.password, role: 'USER' });
    req.subscribe({
      next: u => {
        this.toast.success(id ? 'Collaborator updated' : `Account created for ${u.fullName}`);
        this.router.navigate(['/corp/users', u.id]);
      },
      error: e => { this.error.set(errorMessage(e)); this.saving.set(false); },
    });
  }
}
