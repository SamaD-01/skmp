import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe, TitleCasePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { UsersService } from '../../../../core/services/users.service';
import { SkillsService } from '../../../../core/services/skills.service';
import { ToastService } from '../../../../core/services/toast.service';
import { AuthService } from '../../../../core/services/auth.service';
import { AppUser, SkillDeclaration } from '../../../../core/models';
import { errorMessage } from '../../../../core/http-error';
import { StatusBadge, ViewState } from '../../../../shared/components/ui/ui';

/** Company Administrator: one person of the company, their declared skills and account actions. */
@Component({
  selector: 'app-user-profile',
  imports: [DatePipe, TitleCasePipe, FormsModule, RouterLink, StatusBadge, ViewState],
  templateUrl: './user-profile.html',
  styleUrl: './user-profile.css'
})
export class UserProfile implements OnInit {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private users = inject(UsersService);
  private skills = inject(SkillsService);
  private toast = inject(ToastService);
  protected myId = Number(inject(AuthService).getCurrentUser()?.id);

  protected user = signal<AppUser | null>(null);
  protected declarations = signal<SkillDeclaration[]>([]);
  protected loading = signal(true);
  protected error = signal<string | null>(null);
  protected newPassword = '';
  protected showPassword = signal(false);

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    this.users.get(id).subscribe({
      next: u => { this.user.set(u); this.loading.set(false); },
      error: e => { this.error.set(errorMessage(e)); this.loading.set(false); },
    });
    this.skills.ofUser(id).subscribe({ next: d => this.declarations.set(d), error: () => this.declarations.set([]) });
  }

  protected manageable(u: AppUser): boolean {
    return u.role === 'USER' && u.id !== this.myId;
  }

  toggleActive(u: AppUser): void {
    this.users.setActive(u.id, !u.active).subscribe({
      next: updated => { this.user.set(updated); this.toast.success(updated.active ? 'Account reactivated' : 'Account deactivated'); },
      error: e => this.toast.error(errorMessage(e)),
    });
  }

  resetPassword(u: AppUser): void {
    if (this.newPassword.length < 8) {
      this.toast.error('The new password must have at least 8 characters.');
      return;
    }
    this.users.resetPassword(u.id, this.newPassword).subscribe({
      next: () => { this.newPassword = ''; this.showPassword.set(false); this.toast.success('Password updated'); },
      error: e => this.toast.error(errorMessage(e)),
    });
  }

  remove(u: AppUser): void {
    if (!confirm(`Delete ${u.fullName}'s account? Their skills, requests and learning progress are deleted too. Deactivating keeps them instead.`)) {
      return;
    }
    this.users.delete(u.id).subscribe({
      next: () => { this.toast.success('Account deleted'); this.router.navigate(['/corp/users']); },
      error: e => this.toast.error(errorMessage(e)),
    });
  }
}
