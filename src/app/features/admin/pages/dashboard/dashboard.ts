import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { Company, CompanyService } from '../../../../core/services/company.service';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule } from '@angular/forms';
import { CompanyListComponent } from "../../components/company-list/company-list";
import { CompanyFormComponent } from '../../components/company-form/company-form';

@Component({
  selector: 'app-dashboard',
  imports: [CommonModule, ReactiveFormsModule, CompanyListComponent, CompanyFormComponent],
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

  constructor(
    private companyService: CompanyService,
    private cdr: ChangeDetectorRef  // Add ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    console.log('Dashboard: Component initialized');
    console.log('Dashboard: Checking authentication...');
    this.loadCompanies();
  }

  loadCompanies(): void {
    this.isLoading = true;
    console.log('Dashboard: Loading companies...');
    
    // Test token manually
    const token = localStorage.getItem('auth_token');
    console.log('Dashboard: Token from localStorage:', token ? 'Token exists' : 'No token');
    
    // Use getAllCompanies instead of getCompanies with pagination
    this.companyService.getAllCompanies().subscribe({
      next: (companies) => {
        console.log('Dashboard: Companies loaded successfully:', companies);
        this.companies = companies;
        this.calculateStatistics();
        this.isLoading = false;
        // Trigger change detection manually to avoid expression changed error
        this.cdr.detectChanges();
      },
      error: (error) => {
        console.error('Dashboard: Error loading companies:', error);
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
  }

  onDeleteCompany(companyId: string): void {
    if (confirm('Are you sure you want to delete this company?')) {
      this.companyService.deleteCompany(companyId).subscribe({
        next: () => {
          this.loadCompanies();
          this.showNotification('Company deleted successfully', 'success');
        },
        error: (error) => {
          console.error('Error deleting company:', error);
          this.showNotification('Error deleting company', 'error');
        }
      });
    }
  }

  onStatusToggle(event: {id: string, status: 'active' | 'inactive'}): void {
    this.companyService.updateCompanyStatus(event.id, event.status).subscribe({
      next: () => {
        this.loadCompanies();
        this.showNotification(
          `Company ${event.status === 'active' ? 'activated' : 'deactivated'} successfully`, 
          'success'
        );
      },
      error: (error) => {
        console.error('Error updating company status:', error);
        this.showNotification('Error updating company status', 'error');
      }
    });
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
    // You can implement a toast notification service here
    console.log(`${type.toUpperCase()}: ${message}`);
  }

  getGrowthPercentage(): number {
    // Calculate growth percentage (mock calculation)
    // In a real app, you'd compare with previous period
    return Math.round(Math.random() * 20 + 5); // Mock: 5-25% growth
  }

  getChartData() {
    // Mock chart data for the last 7 days
    const dates = [];
    const data = [];
    
    for (let i = 6; i >= 0; i--) {
      const date = new Date();
      date.setDate(date.getDate() - i);
      dates.push(date.toLocaleDateString('en-US', { month: 'short', day: 'numeric' }));
      data.push(Math.floor(Math.random() * 10) + 1);
    }
    
    return { dates, data };
  }
}