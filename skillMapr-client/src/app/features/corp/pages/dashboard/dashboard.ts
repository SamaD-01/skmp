import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { DashboardService } from '../../../../core/services/dashboard.service';
import { CompanyDashboard } from '../../../../core/models';
import { errorMessage } from '../../../../core/http-error';
import { StatCard, ViewState } from '../../../../shared/components/ui/ui';

/** Company Administrator dashboard: real figures for the administrator's own company only. */
@Component({
  selector: 'app-dashboard',
  imports: [RouterLink, StatCard, ViewState],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.css'
})
export class Dashboard implements OnInit {
  private dashboards = inject(DashboardService);
  protected data = signal<CompanyDashboard | null>(null);
  protected loading = signal(true);
  protected error = signal<string | null>(null);

  ngOnInit(): void {
    this.dashboards.company().subscribe({
      next: d => { this.data.set(d); this.loading.set(false); },
      error: e => { this.error.set(errorMessage(e)); this.loading.set(false); },
    });
  }
}
