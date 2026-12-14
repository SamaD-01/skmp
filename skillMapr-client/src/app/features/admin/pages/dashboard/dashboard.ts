import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { Company, CompanyService } from '../../../../core/services/company.service';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { UsersService } from '../../../../core/services/users.service';
import { ToastService } from '../../../../core/services/toast.service';
import { AppUser } from '../../../../core/models';
import { errorMessage } from '../../../../core/http-error';
import { ReactiveFormsModule } from '@angular/forms';
import { CompanyListComponent } from "../../components/company-list/company-list";
import { CompanyFormComponent } from '../../components/company-form/company-form';

@Component({
  selector: 'app-dashboard',
  imports: [CommonModule, FormsModule, ReactiveFormsModule, CompanyListComponent, CompanyFormComponent],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.css'
})
export class Dashboard implements OnInit {
  companies: Company[] = [];
  isLoading = true;
  showForm = false;
  showCompanyView = false;
  editingCompany: Company | null = null;
  selectedCompany: Company | null = null;
  currentView: 'list' | 'form' | 'view' = 'list';

  // Statistics
  totalCompanies = 0;
  activeCompanies = 0;
  inactiveCompanies = 0;
  recentCompanies = 0;
  growthPercentage = 0;

  constructor(
    private companyService: CompanyService,
    private cdr: ChangeDetectorRef,
    private usersService: UsersService,
    private toast: ToastService
  ) {}

  ngOnInit(): void {
    this.loadCompanies();
  }

  /** Current (non-archived) companies; the statistics below are computed from them. */
  loadCompanies(): void {
    this.isLoading = true;
    this.companyService.listCompanies().subscribe({
      next: (companies) => {
        this.companies = companies;
        this.calculateStatistics();
        this.isLoading = false;
        // Trigger change detection manually to avoid expression changed error
        this.cdr.detectChanges();
      },
      error: (error) => {
        this.showNotification(error.message || 'Could not load companies', 'error');
        this.isLoading = false;
        this.cdr.detectChanges();
      }
    });
  }

  calculateStatistics(): void {
    this.totalCompanies = this.companies.length;
    this.activeCompanies = this.companies.filter(c => c.status === 'active').length;
    this.inactiveCompanies = this.companies.filter(c => c.status === 'inactive').length;
    
    // Companies created in the last 30 days
    const thirtyDaysAgo = new Date();
    thirtyDaysAgo.setDate(thirtyDaysAgo.getDate() - 30);
    this.recentCompanies = this.companies.filter(c => 
      c.createdAt && new Date(c.createdAt) > thirtyDaysAgo
    ).length;

    // Growth over the last 30 days relative to the companies that existed before.
    const previous = this.totalCompanies - this.recentCompanies;
    this.growthPercentage = previous > 0
      ? Math.round((this.recentCompanies / previous) * 100)
      : (this.recentCompanies > 0 ? 100 : 0);
  }

  // Navigation methods
  showCreateForm(): void {
    this.editingCompany = null;
    this.currentView = 'form';
  }

  showCompanyList(): void {
    this.currentView = 'list';
    this.editingCompany = null;
    this.selectedCompany = null;
  }

  // Event handlers from child components
  onEditCompany(company: Company): void {
    this.editingCompany = company;
    this.currentView = 'form';
  }

  onViewCompany(company: Company): void {
    this.selectedCompany = company;
    this.currentView = 'view';
    this.loadAdmins(company);
  }

  // ---- Company administrators (individual accounts) ----

  admins: AppUser[] = [];
  adminsError = '';
  newAdmin = { fullName: '', email: '', password: '' };
  addingAdmin = false;

  loadAdmins(company: Company): void {
    this.admins = [];
    this.adminsError = '';
    if (company.status === 'archived') return;
    this.companyService.getAdmins(company.id!).subscribe({
      next: list => { this.admins = list; this.cdr.detectChanges(); },
      error: e => { this.adminsError = e.message; this.cdr.detectChanges(); },
    });
  }

  addAdmin(company: Company): void {
    const { fullName, email, password } = this.newAdmin;
    if (!fullName.trim() || !email.trim() || password.length < 8) {
      this.showNotification('Name, email and a password of at least 8 characters are required', 'error');
      return;
    }
    this.addingAdmin = true;
    this.usersService.create({ fullName: fullName.trim(), email: email.trim(), password,
        role: 'COMPANY_ADMIN', companyId: Number(company.id) }).subscribe({
      next: u => {
        this.addingAdmin = false;
        this.newAdmin = { fullName: '', email: '', password: '' };
        this.showNotification(`${u.fullName} can now sign in as administrator of ${company.name}`, 'success');
        this.loadAdmins(company);
      },
      error: e => { this.addingAdmin = false; this.showNotification(errorMessage(e), 'error'); this.cdr.detectChanges(); },
    });
  }

  // The list component has already called the API; the dashboard only refreshes and notifies.
  // (Previously both called it, which archived/toggled twice.)
  onDeleteCompany(_companyId: string): void {
    this.loadCompanies();
    this.showNotification('Company archived. Its accounts are blocked; you can restore it from “Archived”.', 'success');
  }

  onStatusToggle(event: {id: string, status: 'active' | 'inactive'}): void {
    this.loadCompanies();
    this.showNotification(`Company ${event.status === 'active' ? 'activated' : 'suspended'}`, 'success');
  }

  onFormSave(company: Company): void {
    this.loadCompanies();
    this.currentView = 'list';
    this.showNotification(
      this.editingCompany ? 'Company updated successfully' : 'Company created successfully',
      'success'
    );
  }

  onFormCancel(): void {
    this.currentView = 'list';
    this.editingCompany = null;
  }

  // Utility methods
  private showNotification(message: string, type: 'success' | 'error'): void {
    type === 'success' ? this.toast.success(message) : this.toast.error(message);
  }

  getGrowthPercentage(): number {
    // Must be stable between change-detection passes (no random values in templates).
    return this.growthPercentage;
  }
}