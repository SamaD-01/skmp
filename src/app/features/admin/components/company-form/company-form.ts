import { Component, EventEmitter, Input, OnInit, Output } from '@angular/core';
import { Company, CompanyService, CompanyCreateRequest, CompanyUpdateRequest } from '../../../../core/services/company.service';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-company-form',
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './company-form.html',
  styleUrl: './company-form.css'
})
export class CompanyFormComponent implements OnInit {
  @Input() company: Company | null = null;
  @Input() isEdit = false;
  @Output() onCancel = new EventEmitter<void>();
  @Output() onSave = new EventEmitter<Company>();

  companyForm: FormGroup;
  isLoading = false;
  showPassword = false;
  showConfirmPassword = false;
  errorMessage = '';

  constructor(
    private fb: FormBuilder,
    private companyService: CompanyService
  ) {
    this.companyForm = this.createForm();
  }

  ngOnInit(): void {
    if (this.company && this.isEdit) {
      this.populateForm();
      this.updateValidatorsForEdit();
    }
  }

  private createForm(): FormGroup {
    return this.fb.group({
      name: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(100)]],
      email: ['', [Validators.required, Validators.email]],
      loginEmail: ['', [Validators.required, Validators.email]],
      phone: [''],
      address: ['', [Validators.maxLength(500)]],
      website: [''],
      description: ['', [Validators.maxLength(1000)]],
      logo: [''],
      contactPerson: [''],
      status: ['active', Validators.required],
      password: ['', this.isEdit ? [] : [Validators.required, Validators.minLength(8)]],
      confirmPassword: ['', this.isEdit ? [] : [Validators.required]]
    }, { validators: this.passwordMatchValidator });
  }

  private updateValidatorsForEdit(): void {
    // Remove required validators for password fields in edit mode
    const passwordControl = this.companyForm.get('password');
    const confirmPasswordControl = this.companyForm.get('confirmPassword');
    
    if (passwordControl) {
      passwordControl.setValidators([Validators.minLength(8)]);
      passwordControl.updateValueAndValidity();
    }
    
    if (confirmPasswordControl) {
      confirmPasswordControl.setValidators([]);
      confirmPasswordControl.updateValueAndValidity();
    }
  }

  private passwordMatchValidator = (form: FormGroup) => {
    const password = form.get('password');
    const confirmPassword = form.get('confirmPassword');
    
    // Skip validation if in edit mode and password is empty
    if (this.isEdit && (!password?.value || password.value.trim() === '')) {
      return null;
    }
    
    if (password && confirmPassword && password.value !== confirmPassword.value) {
      confirmPassword.setErrors({ passwordMismatch: true });
      return { passwordMismatch: true };
    }
    
    return null;
  }

  private populateForm(): void {
    if (this.company) {
      this.companyForm.patchValue({
        name: this.company.name,
        email: this.company.email,
        loginEmail: this.company.loginEmail,
        phone: this.company.phone || '',
        address: this.company.address || '',
        website: this.company.website || '',
        description: this.company.description || '',
        logo: this.company.logo || '',
        contactPerson: this.company.contactPerson || '',
        status: this.company.status
      });
    }
  }

  onSubmit(): void {
    if (this.companyForm.valid) {
      this.isLoading = true;
      this.errorMessage = '';
      
      const formData = { ...this.companyForm.value };
      
      // Remove confirmPassword before sending
      delete formData.confirmPassword;
      
      // If editing and password is empty, remove it
      if (this.isEdit && (!formData.password || formData.password.trim() === '')) {
        delete formData.password;
      }

      const operation = this.isEdit && this.company?.id
        ? this.companyService.updateCompany(this.company.id, formData as CompanyUpdateRequest)
        : this.companyService.createCompany(formData as CompanyCreateRequest);

      operation.subscribe({
        next: (company) => {
          this.isLoading = false;
          this.onSave.emit(company);
          this.resetForm();
        },
        error: (error) => {
          this.isLoading = false;
          this.errorMessage = error.message || 'An error occurred while saving the company';
          console.error('Error saving company:', error);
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
    this.companyForm.reset();
    this.companyForm.patchValue({ status: 'active' });
    this.errorMessage = '';
    this.showPassword = false;
    this.showConfirmPassword = false;
  }

  private markFormGroupTouched(): void {
    Object.keys(this.companyForm.controls).forEach(key => {
      const control = this.companyForm.get(key);
      control?.markAsTouched();
    });
  }

  togglePasswordVisibility(): void {
    this.showPassword = !this.showPassword;
  }

  toggleConfirmPasswordVisibility(): void {
    this.showConfirmPassword = !this.showConfirmPassword;
  }

  getFieldError(fieldName: string): string {
    const field = this.companyForm.get(fieldName);
    if (field?.errors && field.touched) {
      if (field.errors['required']) return `${this.getFieldDisplayName(fieldName)} is required`;
      if (field.errors['email']) return 'Please enter a valid email address';
      if (field.errors['minlength']) {
        const requiredLength = field.errors['minlength'].requiredLength;
        return `${this.getFieldDisplayName(fieldName)} must be at least ${requiredLength} characters`;
      }
      if (field.errors['maxlength']) {
        const maxLength = field.errors['maxlength'].requiredLength;
        return `${this.getFieldDisplayName(fieldName)} cannot exceed ${maxLength} characters`;
      }
      if (field.errors['passwordMismatch']) return 'Passwords do not match';
    }
    return '';
  }

  private getFieldDisplayName(fieldName: string): string {
    const displayNames: { [key: string]: string } = {
      name: 'Company Name',
      email: 'Email',
      loginEmail: 'Login Email',
      phone: 'Phone',
      address: 'Address',
      website: 'Website',
      description: 'Description',
      logo: 'Logo URL',
      contactPerson: 'Contact Person',
      status: 'Status',
      password: 'Password',
      confirmPassword: 'Confirm Password'
    };
    return displayNames[fieldName] || fieldName;
  }

  // Helper method to check if field has error
  hasFieldError(fieldName: string): boolean {
    const field = this.companyForm.get(fieldName);
    return !!(field?.errors && field.touched);
  }
}