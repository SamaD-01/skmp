import { Component, Input, OnInit, Output, EventEmitter } from '@angular/core';
import { Project, ProjectService } from '../../../../core/services/project.service';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-project-list',
  imports: [CommonModule],
  templateUrl: './project-list.html',
  styleUrl: './project-list.css'
})
export class ProjectList implements OnInit {
  @Input() companyId!: number;
  @Output() onEdit = new EventEmitter<Project>();
  @Output() onCreate = new EventEmitter<void>();

  projects: Project[] = [];
  filteredProjects: Project[] = [];
  paginatedProjects: Project[] = [];
  
  // UI State
  isLoading = false;
  viewMode: 'grid' | 'list' = 'grid';
  searchTerm = '';
  selectedProjects = new Set<number>();
  showDeleteConfirm = false;
  projectToDelete: number | null = null;

  // Pagination
  currentPage = 1;
  itemsPerPage = 9;
  totalPages = 1;
  pageNumbers: number[] = [];

  // Sorting
  sortBy = 'name';
  sortOrder: 'asc' | 'desc' = 'asc';

  constructor(private projectService: ProjectService) {}

  ngOnInit(): void {
    this.loadProjects();
  }

  loadProjects(): void {
    this.isLoading = true;
    this.projectService.getProjectsByCompany(this.companyId).subscribe({
      next: (projects) => {
        this.projects = projects;
        this.applyFiltersAndSort();
        this.isLoading = false;
      },
      error: (error) => {
        console.error('Error loading projects:', error);
        this.isLoading = false;
      }
    });
  }

  onSearch(event: Event): void {
    const target = event.target as HTMLInputElement;
    this.searchTerm = target.value.toLowerCase();
    this.currentPage = 1;
    this.applyFiltersAndSort();
  }

  onSort(sortBy: string): void {
    if (this.sortBy === sortBy) {
      this.sortOrder = this.sortOrder === 'asc' ? 'desc' : 'asc';
    } else {
      this.sortBy = sortBy;
      this.sortOrder = 'asc';
    }
    this.applyFiltersAndSort();
  }

  toggleViewMode(): void {
    this.viewMode = this.viewMode === 'grid' ? 'list' : 'grid';
  }

  private applyFiltersAndSort(): void {
    // Filter
    this.filteredProjects = this.projects.filter(project =>
      project.name.toLowerCase().includes(this.searchTerm) ||
      (project.description && project.description.toLowerCase().includes(this.searchTerm)) ||
      project.status.toLowerCase().includes(this.searchTerm) ||
      project.priority.toLowerCase().includes(this.searchTerm)
    );

    // Sort
    this.filteredProjects.sort((a, b) => {
      let aValue: any = a[this.sortBy as keyof Project];
      let bValue: any = b[this.sortBy as keyof Project];

      if (typeof aValue === 'string') aValue = aValue.toLowerCase();
      if (typeof bValue === 'string') bValue = bValue.toLowerCase();

      if (aValue < bValue) return this.sortOrder === 'asc' ? -1 : 1;
      if (aValue > bValue) return this.sortOrder === 'asc' ? 1 : -1;
      return 0;
    });

    this.updatePagination();
  }

  private updatePagination(): void {
    this.totalPages = Math.ceil(this.filteredProjects.length / this.itemsPerPage);
    this.currentPage = Math.min(this.currentPage, this.totalPages || 1);
    
    const startIndex = (this.currentPage - 1) * this.itemsPerPage;
    const endIndex = startIndex + this.itemsPerPage;
    this.paginatedProjects = this.filteredProjects.slice(startIndex, endIndex);

    this.updatePageNumbers();
  }

  private updatePageNumbers(): void {
    const maxVisiblePages = 5;
    const startPage = Math.max(1, this.currentPage - Math.floor(maxVisiblePages / 2));
    const endPage = Math.min(this.totalPages, startPage + maxVisiblePages - 1);
    
    this.pageNumbers = [];
    for (let i = startPage; i <= endPage; i++) {
      this.pageNumbers.push(i);
    }
  }

  changePage(page: number): void {
    if (page >= 1 && page <= this.totalPages) {
      this.currentPage = page;
      this.updatePagination();
    }
  }

  // Project Actions
  createProject(): void {
    this.onCreate.emit();
  }

  editProject(project: Project): void {
    this.onEdit.emit(project);
  }

  viewProject(project: Project): void {
    // Navigate to project details
    console.log('View project:', project);
  }

  confirmDelete(projectId: number): void {
    this.projectToDelete = projectId;
    this.showDeleteConfirm = true;
  }

  deleteProject(): void {
    if (this.projectToDelete) {
      this.projectService.deleteProject(this.projectToDelete).subscribe({
        next: () => {
          this.projects = this.projects.filter(p => p.id !== this.projectToDelete);
          this.applyFiltersAndSort();
          this.cancelDelete();
        },
        error: (error) => {
          console.error('Error deleting project:', error);
          this.cancelDelete();
        }
      });
    }
  }

  cancelDelete(): void {
    this.showDeleteConfirm = false;
    this.projectToDelete = null;
  }

  toggleProjectStatus(project: Project): void {
    const newStatus = project.status === 'active' ? 'inactive' : 'active';
    this.projectService.updateProjectStatus(project.id!, newStatus).subscribe({
      next: (updatedProject) => {
        const index = this.projects.findIndex(p => p.id === project.id);
        if (index !== -1) {
          this.projects[index] = updatedProject;
          this.applyFiltersAndSort();
        }
      },
      error: (error) => {
        console.error('Error updating project status:', error);
      }
    });
  }

  // Selection
  toggleProjectSelection(projectId: number): void {
    if (this.selectedProjects.has(projectId)) {
      this.selectedProjects.delete(projectId);
    } else {
      this.selectedProjects.add(projectId);
    }
  }

  toggleSelectAll(): void {
    if (this.selectedProjects.size === this.paginatedProjects.length) {
      this.selectedProjects.clear();
    } else {
      this.paginatedProjects.forEach(project => {
        if (project.id) this.selectedProjects.add(project.id);
      });
    }
  }

  isSelected(projectId: number): boolean {
    return this.selectedProjects.has(projectId);
  }

  bulkDelete(): void {
    if (this.selectedProjects.size > 0) {
      // Implement bulk delete
      console.log('Bulk delete:', Array.from(this.selectedProjects));
    }
  }

  // Utility methods
  getStatusColor(status: string): string {
    switch (status) {
      case 'active': return 'text-green-400 bg-green-400/10 border-green-400/20';
      case 'completed': return 'text-blue-400 bg-blue-400/10 border-blue-400/20';
      case 'on_hold': return 'text-yellow-400 bg-yellow-400/10 border-yellow-400/20';
      case 'inactive': return 'text-gray-400 bg-gray-400/10 border-gray-400/20';
      default: return 'text-gray-400 bg-gray-400/10 border-gray-400/20';
    }
  }

  getPriorityColor(priority: string): string {
    switch (priority) {
      case 'critical': return 'text-red-400 bg-red-400/10 border-red-400/20';
      case 'high': return 'text-orange-400 bg-orange-400/10 border-orange-400/20';
      case 'medium': return 'text-yellow-400 bg-yellow-400/10 border-yellow-400/20';
      case 'low': return 'text-green-400 bg-green-400/10 border-green-400/20';
      default: return 'text-gray-400 bg-gray-400/10 border-gray-400/20';
    }
  }

  formatDate(dateString?: string): string {
    if (!dateString) return 'Not set';
    return new Date(dateString).toLocaleDateString();
  }

  formatCurrency(amount?: number): string {
    if (!amount) return 'Not set';
    return new Intl.NumberFormat('en-US', {
      style: 'currency',
      currency: 'USD'
    }).format(amount);
  }

  Math = Math;
}
