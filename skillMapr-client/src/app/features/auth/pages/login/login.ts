import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { AuthService } from '../../../../core/services/auth.service';
import { AuthLayout } from "../../../../shared/components/layout/auth-layout/auth-layout";
import { CommonModule } from '@angular/common';
import { OauthButtons } from "../../components/oauth-buttons/oauth-buttons";

@Component({
  selector: 'app-login',
  imports: [AuthLayout, CommonModule, ReactiveFormsModule, OauthButtons],
  templateUrl: './login.html',
  styleUrl: './login.css'
})
export class Login implements OnInit {
  loginForm: FormGroup;
  forgotForm: FormGroup;
  activeRole: string = 'user';
  loading: boolean = false;
  forgotLoading: boolean = false;
  showPassword: boolean = false;
  showForgotModal: boolean = false;
  errorMessage: string = '';

  roles = [
    { value: 'user', label: 'User', icon: 'fas fa-user' },
    { value: 'corp', label: 'Corporate', icon: 'fas fa-building' },
    { value: 'super_admin', label: 'Super Admin', icon: 'fas fa-crown' }
  ];

  constructor(
    private fb: FormBuilder,
    private authService: AuthService,
    private router: Router,
    private route: ActivatedRoute
  ) {
    this.loginForm = this.fb.group({
      email: ['', [Validators.required, Validators.email]],
      domain: [''],
      password: ['', [Validators.required, Validators.minLength(6)]],
      rememberMe: [false]
    });

    this.forgotForm = this.fb.group({
      email: ['', [Validators.required, Validators.email]]
    });
  }

  ngOnInit(): void {
    const roleParam = this.route.snapshot.queryParams['role'];
    if (roleParam && this.roles.find(r => r.value === roleParam)) {
      this.activeRole = roleParam;
    }
    this.updateFormValidation();
  }

  setActiveRole(role: string): void {
    this.activeRole = role;
    this.errorMessage = '';
    this.updateFormValidation();
  }

  private updateFormValidation(): void {
    const emailControl = this.loginForm.get('email');
    const domainControl = this.loginForm.get('domain');

    // All roles now use email field with same validation
    emailControl?.setValidators([Validators.required, Validators.email]);
    emailControl?.updateValueAndValidity();
    
    // Domain field is no longer used
    domainControl?.clearValidators();
    domainControl?.setValue('');
    domainControl?.updateValueAndValidity();
  }

  getRoleButtonClass(role: string): string {
    const baseClass = 'flex-1 py-2 px-3 rounded-md text-sm font-medium transition-all duration-200 flex items-center justify-center space-x-2';
    return role === this.activeRole 
      ? `${baseClass} bg-purple-600 text-white shadow-lg` 
      : `${baseClass} text-gray-300 hover:text-white hover:bg-gray-700`;
  }

  getSubtitle(): string {
    switch (this.activeRole) {
      case 'super_admin': return 'Super Admin Access';
      case 'corp': return 'Corporate Dashboard Access';
      case 'user': return 'Access your skill portfolio';
      default: return 'Sign in to your account';
    }
  }

  getInputLabel(): string {
    return this.activeRole === 'corp' ? 'Company Email' : 'Email Address';
  }

  getInputType(): string {
    return 'email';
  }

  getInputControl(): string {
    return 'email';
  }

  getInputPlaceholder(): string {
    switch (this.activeRole) {
      case 'corp': return 'Enter company admin email';
      case 'super_admin': return 'Enter admin email';
      default: return 'Enter your email address';
    }
  }

  getInputIcon(): string {
    return this.activeRole === 'corp' ? 'fas fa-building' : 'fas fa-envelope';
  }

  getSubmitButtonText(): string {
    switch (this.activeRole) {
      case 'super_admin': return 'Access Admin Panel';
      case 'corp': return 'Access Corporate Dashboard';
      default: return 'Sign In';
    }
  }

  isFieldInvalid(field: string): boolean {
    const control = this.loginForm.get(field);
    return !!(control && control.invalid && (control.dirty || control.touched));
  }

  getFieldError(field: string): string {
    const control = this.loginForm.get(field);
    if (control?.errors) {
      if (control.errors['required']) return `${field} is required`;
      if (control.errors['email']) return 'Please enter a valid email address';
      if (control.errors['minlength']) return `${field} must be at least 6 characters`;
    }
    return '';
  }

  togglePassword(): void {
    this.showPassword = !this.showPassword;
  }

  onSubmit(): void {
    if (this.loginForm.valid && !this.loading) {
      this.loading = true;
      this.errorMessage = '';

      const credentials = {
        email: this.loginForm.get('email')?.value,
        domain: this.loginForm.get('domain')?.value,
        password: this.loginForm.get('password')?.value
      };

      let authMethod;
      switch (this.activeRole) {
        case 'super_admin':
          authMethod = this.authService.loginSuperAdmin(credentials);
          break;
        case 'corp':
          authMethod = this.authService.loginCorp(credentials);
          break;
        default:
          authMethod = this.authService.loginUser(credentials);
      }

      authMethod.subscribe({
        next: (response) => {
          this.loading = false;
          // Navigation is handled in AuthService
        },
        error: (error) => {
          this.loading = false;
          console.log('Login error:', error);
          console.log('Error status:', error.status);
          console.log('Error details:', error.error);
          console.log('Request payload:', credentials);
          console.log('Active role:', this.activeRole);
          this.errorMessage = error.error?.message || 'Login failed. Please try again.';
        }
      });
    }
  }

  onGoogleLogin(): void {
    this.loading = true;
    // This will redirect, so loading state might not be visible
    this.authService.loginWithGoogle();
  }

  onGithubLogin(): void {
    this.loading = true;
    // This will redirect, so loading state might not be visible
    this.authService.loginWithGithub();
  }

  openForgotPassword(): void {
    this.showForgotModal = true;
  }

  closeForgotModal(): void {
    this.showForgotModal = false;
    this.forgotForm.reset();
  }

  onForgotSubmit(): void {
    if (this.forgotForm.valid && !this.forgotLoading) {
      this.forgotLoading = true;
      const email = this.forgotForm.get('email')?.value;
      
      this.authService.forgotPassword(email).subscribe({
        next: (response) => {
          this.forgotLoading = false;
          this.closeForgotModal();
          // Show success message
          this.errorMessage = '';
        },
        error: (error) => {
          this.forgotLoading = false;
          this.errorMessage = error.error?.message || 'Failed to send reset email.';
        }
      });
    }
  }
}