import { Component, EventEmitter, Input, OnInit, Output } from '@angular/core';
import { Project, ProjectService, ProjectCreateRequest, ProjectUpdateRequest } from '../../../../core/services/project.service';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-project-form',
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './project-form.html',
  styleUrl: './project-form.css'
})
export class ProjectForm implements OnInit {
  @Input() project: Project | null = null;
  @Input() isEdit = false;
  @Input() companyId!: number;
  @Output() onCancel = new EventEmitter<void>();
  @Output() onSave = new EventEmitter<Project>();

  projectForm: FormGroup;
  isLoading = false;
  errorMessage = '';

  statusOptions = [
    { value: 'active', label: 'Active', color: 'text-green-400' },
    { value: 'inactive', label: 'Inactive', color: 'text-gray-400' },
    { value: 'completed', label: 'Completed', color: 'text-blue-400' },
    { value: 'on_hold', label: 'On Hold', color: 'text-yellow-400' }
  ];

  priorityOptions = [
    { value: 'low', label: 'Low', color: 'text-green-400' },
    { value: 'medium', label: 'Medium', color: 'text-yellow-400' },
    { value: 'high', label: 'High', color: 'text-orange-400' },
    { value: 'critical', label: 'Critical', color: 'text-red-400' }
  ];

  constructor(
    private fb: FormBuilder,
    private projectService: ProjectService
  ) {
    this.projectForm = this.createForm();
  }

  ngOnInit(): void {
    if (this.project && this.isEdit) {
      this.populateForm();
    }
  }

  private createForm(): FormGroup {
    return this.fb.group({
      name: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(100)]],
      description: ['', [Validators.maxLength(1000)]],
      status: ['active', Validators.required],
      priority: ['medium', Validators.required],
      startDate: [''],
      endDate: [''],
      budget: [null, [Validators.min(0)]],
      managerId: [null],
      skills: [''],
      progress: [0, [Validators.min(0), Validators.max(100)]]
    });
  }

  private populateForm(): void {
    if (this.project) {
      this.projectForm.patchValue({
        name: this.project.name,
        description: this.project.description || '',
        status: this.project.status,
        priority: this.project.priority,
        startDate: this.project.startDate ? this.formatDateForInput(this.project.startDate) : '',
        endDate: this.project.endDate ? this.formatDateForInput(this.project.endDate) : '',
        budget: this.project.budget || null,
        managerId: this.project.managerId || null,
        skills: this.project.skills ? this.project.skills.join(', ') : '',
        progress: this.project.progress || 0
      });
    }
  }

  private formatDateForInput(dateString: string): string {
    const date = new Date(dateString);
    return date.toISOString().split('T')[0];
  }

  onSubmit(): void {
    if (this.projectForm.valid) {
      this.isLoading = true;
      this.errorMessage = '';
      
      const formData = { ...this.projectForm.value };
      
      // Process skills as array
      if (formData.skills) {
        formData.skills = formData.skills.split(',').map((skill: string) => skill.trim()).filter((skill: string) => skill);
      } else {
        formData.skills = [];
      }

      // Add companyId
      formData.companyId = this.companyId;

      const operation = this.isEdit && this.project?.id
        ? this.projectService.updateProject(this.project.id, formData as ProjectUpdateRequest)
        : this.projectService.createProject(formData as ProjectCreateRequest);

      operation.subscribe({
        next: (project) => {
          this.isLoading = false;
          this.onSave.emit(project);
          this.resetForm();
        },
        error: (error) => {
          this.isLoading = false;
          this.errorMessage = error.message || 'An error occurred while saving the project';
          console.error('Error saving project:', error);
        }
      });
    } else {
      this.markFormGroupTouched();
    }
  }

  cancel(): void {
    this.onCancel.emit();
    this.resetForm();
  }

  private resetForm(): void {
    this.projectForm.reset();
    this.projectForm.patchValue({ 
      status: 'active',
      priority: 'medium',
      progress: 0
    });
    this.errorMessage = '';
  }

  private markFormGroupTouched(): void {
    Object.keys(this.projectForm.controls).forEach(key => {
      const control = this.projectForm.get(key);
      control?.markAsTouched();
    });
  }

  getFieldError(fieldName: string): string {
    const field = this.projectForm.get(fieldName);
    if (field?.errors && field.touched) {
      if (field.errors['required']) return `${this.getFieldDisplayName(fieldName)} is required`;
      if (field.errors['minlength']) {
        const requiredLength = field.errors['minlength'].requiredLength;
        return `${this.getFieldDisplayName(fieldName)} must be at least ${requiredLength} characters`;
      }
      if (field.errors['maxlength']) {
        const maxLength = field.errors['maxlength'].requiredLength;
        return `${this.getFieldDisplayName(fieldName)} cannot exceed ${maxLength} characters`;
      }
      if (field.errors['min']) {
        const minValue = field.errors['min'].min;
        return `${this.getFieldDisplayName(fieldName)} must be at least ${minValue}`;
      }
      if (field.errors['max']) {
        const maxValue = field.errors['max'].max;
        return `${this.getFieldDisplayName(fieldName)} cannot exceed ${maxValue}`;
      }
    }
    return '';
  }

  private getFieldDisplayName(fieldName: string): string {
    const displayNames: { [key: string]: string } = {
      name: 'Project Name',
      description: 'Description',
      status: 'Status',
      priority: 'Priority',
      startDate: 'Start Date',
      endDate: 'End Date',
      budget: 'Budget',
      managerId: 'Manager',
      skills: 'Skills',
      progress: 'Progress'
    };
    return displayNames[fieldName] || fieldName;
  }

  hasFieldError(fieldName: string): boolean {
    const field = this.projectForm.get(fieldName);
    return !!(field?.errors && field.touched);
  }
}
