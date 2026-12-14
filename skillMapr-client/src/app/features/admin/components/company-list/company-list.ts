import { Component, EventEmitter, Input, OnInit, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Company, CompanyService } from '../../../../core/services/company.service';

@Component({
  selector: 'app-company-list',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './company-list.html',
  styleUrl: './company-list.css'
})
export class CompanyListComponent implements OnInit {
  @Input() companies: Company[] = [];
  @Output() onEdit = new EventEmitter<Company>();
  @Output() onDelete = new EventEmitter<string>();
  @Output() onView = new EventEmitter<Company>();
  @Output() onStatusToggle = new EventEmitter<{id: string, status: 'active' | 'inactive'}>();
  @Output() onRefresh = new EventEmitter<void>();

  // Make Math available in template
  Math = Math;

  searchTerm = '';
  sortBy: 'name' | 'email' | 'status' | 'createdAt' = 'name';
  sortDirection: 'asc' | 'desc' = 'asc';
  currentPage = 1;
  itemsPerPage = 10;
  selectedCompanies: Set<string> = new Set();
  showDeleteConfirm = false;
  companyToDelete: string | null = null;
  viewMode: 'grid' | 'list' = 'grid';
  isLoading = false;
  errorMessage = '';

  constructor(private companyService: CompanyService) {}

  ngOnInit(): void {
    this.loadCompanies();
  }

  /** 'current' = active + suspended companies; 'archived' = archived ones (restorable). */
  scope: 'current' | 'archived' = 'current';

  setScope(scope: 'current' | 'archived'): void {
    this.scope = scope;
    this.selectedCompanies.clear();
    this.currentPage = 1;
    this.loadCompanies();
  }

  restoreCompany(company: Company): void {
    this.companyService.restoreCompany(company.id!).subscribe({
      next: () => {
        this.companies = this.companies.filter(c => c.id !== company.id);
        this.onRefresh.emit();
      },
      error: (error) => this.errorMessage = error.message || 'Failed to restore company',
    });
  }

  loadCompanies(): void {
    this.isLoading = true;
    this.errorMessage = '';

    this.companyService.listCompanies(this.scope === 'archived' ? 'archived' : undefined).subscribe({
      next: (companies) => {
        this.companies = companies;
        this.isLoading = false;
      },
      error: (error) => {
        this.errorMessage = error.message || 'Failed to load companies';
        this.isLoading = false;
      }
    });
  }

  get filteredCompanies(): Company[] {
    let filtered = this.companies.filter(company =>
      company.name.toLowerCase().includes(this.searchTerm.toLowerCase()) ||
      company.email.toLowerCase().includes(this.searchTerm.toLowerCase()) ||
      (company.contactPerson ?? '').toLowerCase().includes(this.searchTerm.toLowerCase()) ||
      (company.contactPerson && company.contactPerson.toLowerCase().includes(this.searchTerm.toLowerCase()))
    );

    // Sort
    filtered.sort((a, b) => {
      let aValue: any = a[this.sortBy];
      let bValue: any = b[this.sortBy];

      if (this.sortBy === 'createdAt') {
        aValue = new Date(aValue || 0);
        bValue = new Date(bValue || 0);
      } else {
        aValue = aValue?.toString().toLowerCase() || '';
        bValue = bValue?.toString().toLowerCase() || '';
      }

      if (aValue < bValue) return this.sortDirection === 'asc' ? -1 : 1;
      if (aValue > bValue) return this.sortDirection === 'asc' ? 1 : -1;
      return 0;
    });

    return filtered;
  }

  get paginatedCompanies(): Company[] {
    const startIndex = (this.currentPage - 1) * this.itemsPerPage;
    return this.filteredCompanies.slice(startIndex, startIndex + this.itemsPerPage);
  }

  get totalPages(): number {
    return Math.ceil(this.filteredCompanies.length / this.itemsPerPage);
  }

  get pageNumbers(): number[] {
    const pages = [];
    const totalPages = this.totalPages;
    const currentPage = this.currentPage;
    
    // Show max 5 page numbers
    let startPage = Math.max(1, currentPage - 2);
    let endPage = Math.min(totalPages, startPage + 4);
    
    if (endPage - startPage < 4) {
      startPage = Math.max(1, endPage - 4);
    }
    
    for (let i = startPage; i <= endPage; i++) {
      pages.push(i);
    }
    
    return pages;
  }

  onSearch(event: any): void {
    this.searchTerm = event.target.value;
    this.currentPage = 1;
  }

  onSort(field: 'name' | 'email' | 'status' | 'createdAt'): void {
    if (this.sortBy === field) {
      this.sortDirection = this.sortDirection === 'asc' ? 'desc' : 'asc';
    } else {
      this.sortBy = field;
      this.sortDirection = 'asc';
    }
  }

  changePage(page: number): void {
    if (page >= 1 && page <= this.totalPages) {
      this.currentPage = page;
    }
  }

  editCompany(company: Company): void {
    this.onEdit.emit(company);
  }

  viewCompany(company: Company): void {
    this.onView.emit(company);
  }

  confirmDelete(companyId: string): void {
    this.companyToDelete = companyId;
    this.showDeleteConfirm = true;
  }

  deleteCompany(): void {
    if (this.companyToDelete) {
      this.isLoading = true;
      this.companyService.deleteCompany(this.companyToDelete).subscribe({
        next: () => {
          this.onDelete.emit(this.companyToDelete!);
          this.showDeleteConfirm = false;
          this.companyToDelete = null;
          this.isLoading = false;
          this.loadCompanies(); // Refresh the list
        },
        error: (error) => {
          this.errorMessage = error.message || 'Failed to archive company';
          this.isLoading = false;
        }
      });
    }
  }

  cancelDelete(): void {
    this.showDeleteConfirm = false;
    this.companyToDelete = null;
  }

  toggleCompanyStatus(company: Company): void {
    const newStatus = company.status === 'active' ? 'inactive' : 'active';
    
    this.companyService.updateCompanyStatus(company.id!, newStatus).subscribe({
      next: (updatedCompany) => {
        this.onStatusToggle.emit({ id: company.id!, status: newStatus as 'active' | 'inactive' });
        // Update the company in the local array
        const index = this.companies.findIndex(c => c.id === company.id);
        if (index !== -1) {
          this.companies[index] = updatedCompany;
        }
      },
      error: (error) => {
        this.errorMessage = error.message || 'Failed to update company status';
      }
    });
  }

  toggleCompanySelection(companyId: string): void {
    if (this.selectedCompanies.has(companyId)) {
      this.selectedCompanies.delete(companyId);
    } else {
      this.selectedCompanies.add(companyId);
    }
  }

  toggleSelectAll(): void {
    if (this.selectedCompanies.size === this.paginatedCompanies.length) {
      this.selectedCompanies.clear();
    } else {
      this.paginatedCompanies.forEach(company => {
        if (company.id) this.selectedCompanies.add(company.id);
      });
    }
  }

  bulkDelete(): void {
    if (this.selectedCompanies.size > 0) {
      this.isLoading = true;
      const deletePromises = Array.from(this.selectedCompanies).map(id => 
        this.companyService.deleteCompany(id).toPromise()
      );

      Promise.all(deletePromises).then(() => {
        this.onRefresh.emit();
        this.selectedCompanies.clear();
        this.isLoading = false;
        this.loadCompanies();
      }).catch(error => {
        this.errorMessage = 'Failed to archive some companies';
        this.isLoading = false;
      });
    }
  }

  searchCompanies(): void {
    if (this.searchTerm.trim()) {
      this.companyService.searchCompanies(this.searchTerm).subscribe({
        next: (companies) => {
          this.companies = companies;
          this.currentPage = 1;
        },
        error: (error) => {
          this.errorMessage = error.message || 'Search failed';
        }
      });
    } else {
      this.loadCompanies();
    }
  }

  refreshCompanies(): void {
    this.onRefresh.emit();
    this.loadCompanies();
  }

  isSelected(companyId: string): boolean {
    return this.selectedCompanies.has(companyId);
  }

  get allCurrentPageSelected(): boolean {
    return this.paginatedCompanies.length > 0 && 
           this.paginatedCompanies.every(company => 
             company.id && this.selectedCompanies.has(company.id)
           );
  }

  toggleViewMode(): void {
    this.viewMode = this.viewMode === 'grid' ? 'list' : 'grid';
  }

  getStatusColor(status: string): string {
    return status === 'active' 
      ? 'bg-green-500/20 text-green-400 border-green-500/30' 
      : 'bg-red-500/20 text-red-400 border-red-500/30';
  }

  formatDate(date: Date | string | undefined): string {
    if (!date) return 'N/A';
    return new Date(date).toLocaleDateString('en-US', {
      year: 'numeric',
      month: 'short',
      day: 'numeric'
    });
  }

  clearError(): void {
    this.errorMessage = '';
  }
}