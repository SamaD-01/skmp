import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../../../core/services/auth.service';
import { ToastService } from '../../../../core/services/toast.service';

interface NavItem {
  label: string;
  link: string;
}

const NAV: Record<string, NavItem[]> = {
  SUPER_ADMIN: [
    { label: 'Companies', link: '/admin/dashboard' },
    { label: 'Skill catalogue', link: '/admin/skills' },
  ],
  COMPANY_ADMIN: [
    { label: 'Dashboard', link: '/corp/dashboard' },
    { label: 'Collaborators', link: '/corp/users' },
    { label: 'Skill reviews', link: '/corp/skill-reviews' },
    { label: 'Projects', link: '/corp/projects' },
    { label: 'Learning paths', link: '/corp/learning' },
  ],
  USER: [
    { label: 'Dashboard', link: '/me/dashboard' },
    { label: 'My skills', link: '/me/skills' },
    { label: 'Projects', link: '/me/projects' },
    { label: 'Learning', link: '/me/learning' },
  ],
};

const ROLE_LABEL: Record<string, string> = {
  SUPER_ADMIN: 'Platform administrator',
  COMPANY_ADMIN: 'Company administrator',
  USER: 'Collaborator',
};

/**
 * Authenticated layout. Navigation only shows what the role may use; the backend still
 * enforces every permission, so hiding a link is a convenience, not a control.
 */
@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app-shell.html',
})
export class AppShell {
  private auth = inject(AuthService);
  protected toasts = inject(ToastService);

  protected user = this.auth.getCurrentUser();
  protected nav = computed(() => NAV[this.user?.role ?? ''] ?? []);
  protected roleLabel = ROLE_LABEL[this.user?.role ?? ''] ?? '';
  protected menuOpen = signal(false);

  protected logout(): void {
    this.auth.logout();
  }
}
