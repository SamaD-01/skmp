import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { UsersService } from '../../../../core/services/users.service';
import { ToastService } from '../../../../core/services/toast.service';
import { AuthService } from '../../../../core/services/auth.service';
import { AppUser } from '../../../../core/models';
import { errorMessage } from '../../../../core/http-error';
import { StatusBadge, ViewState } from '../../../../shared/components/ui/ui';

/** Company Administrator: people of the own company (the backend scopes the list). */
@Component({
  selector: 'app-users-list',
  imports: [FormsModule, RouterLink, StatusBadge, ViewState],
  templateUrl: './users-list.html',
  styleUrl: './users-list.css'
})
export class UsersList implements OnInit {
  private users = inject(UsersService);
  private toast = inject(ToastService);
  protected myId = Number(inject(AuthService).getCurrentUser()?.id);

  protected all = signal<AppUser[]>([]);
  protected loading = signal(true);
  protected error = signal<string | null>(null);
  protected search = signal('');
  protected showInactive = signal(true);

  protected filtered = computed(() => {
    const q = this.search().trim().toLowerCase();
    return this.all()
      .filter(u => this.showInactive() || u.active)
      .filter(u => !q || u.fullName.toLowerCase().includes(q) || u.email.toLowerCase().includes(q))
      .sort((a, b) => a.fullName.localeCompare(b.fullName));
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.users.list().subscribe({
      next: list => { this.all.set(list); this.loading.set(false); this.error.set(null); },
      error: e => { this.error.set(errorMessage(e)); this.loading.set(false); },
    });
  }

  toggleActive(u: AppUser): void {
    this.users.setActive(u.id, !u.active).subscribe({
      next: updated => {
        this.all.update(list => list.map(x => x.id === u.id ? updated : x));
        this.toast.success(`${u.fullName} ${updated.active ? 'reactivated' : 'deactivated'}`);
      },
      error: e => this.toast.error(errorMessage(e)),
    });
  }
}
