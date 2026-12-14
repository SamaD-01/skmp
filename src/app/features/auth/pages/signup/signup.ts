import { Component, OnInit } from '@angular/core';
import { AuthLayout } from "../../../../shared/components/layout/auth-layout/auth-layout";
import { FormBuilder, FormGroup, Validators, AbstractControl, ReactiveFormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { AuthService } from '../../../../core/services/auth.service';
import { Router } from '@angular/router';
import { OauthButtons } from "../../components/oauth-buttons/oauth-buttons";

@Component({
  selector: 'app-signup',
  imports: [AuthLayout, ReactiveFormsModule, CommonModule, OauthButtons],
  templateUrl: './signup.html',
  styleUrl: './signup.css'
})
export class Signup implements OnInit {
  signupForm: FormGroup;
  currentStep: number = 1;
  loading: boolean = false;
  showPassword: boolean = false;
  showConfirmPassword: boolean = false;
  errorMessage: string = '';
  passwordStrength: { class: string }[] = [];
  passwordStrengthText: string = '';

  constructor(
    private fb: FormBuilder,
    private authService: AuthService,
    private router: Router
  ) {
    this.signupForm = this.fb.group({
      firstName: ['', [Validators.required]],
      lastName: ['', [Validators.required]],
      email: ['', [Validators.required, Validators.email]],
      phone: [''],
      password: ['', [Validators.required, Validators.minLength(8), this.passwordValidator]],
      confirmPassword: ['', [Validators.required]],
      acceptTerms: [false, [Validators.requiredTrue]],
      marketingEmails: [false]
    }, { validators: this.passwordMatchValidator });
  }

  ngOnInit(): void {
    this.signupForm.get('password')?.valueChanges.subscribe(value => {
      this.updatePasswordStrength(value);
    });
  }

  passwordValidator(control: AbstractControl) {
    const value = control.value;
    if (!value) return null;
    
    const hasUpperCase = /[A-Z]/.test(value);
    const hasLowerCase = /[a-z]/.test(value);
    const hasNumbers = /\d/.test(value);
    const hasSpecialChar = /[!@#$%^&*(),.?":{}|<>]/.test(value);
    
    if (value.length < 8 || !hasUpperCase || !hasLowerCase || !hasNumbers) {
      return { weakPassword: true };
    }
    
    return null;
  }

  passwordMatchValidator(form: AbstractControl) {
    const password = form.get('password')?.value;
    const confirmPassword = form.get('confirmPassword')?.value;
    
    if (confirmPassword && password !== confirmPassword) {
      form.get('confirmPassword')?.setErrors({ mismatch: true });
    } else {
      const errors = form.get('confirmPassword')?.errors;
      if (errors) {
        delete errors['mismatch'];
        const hasErrors = Object.keys(errors).length > 0;
        form.get('confirmPassword')?.setErrors(hasErrors ? errors : null);
      }
    }
    
    return null;
  }

  updatePasswordStrength(password: string): void {
    const strength = this.calculatePasswordStrength(password);
    this.passwordStrength = [
      { class: strength >= 1 ? 'bg-red-500' : 'bg-gray-600' },
      { class: strength >= 2 ? 'bg-yellow-500' : 'bg-gray-600' },
      { class: strength >= 3 ? 'bg-blue-500' : 'bg-gray-600' },
      { class: strength >= 4 ? 'bg-green-500' : 'bg-gray-600' }
    ];
    
    const strengthTexts = ['Very Weak', 'Weak', 'Fair', 'Good', 'Strong'];
    this.passwordStrengthText = strengthTexts[strength] || 'Very Weak';
  }

  calculatePasswordStrength(password: string): number {
    let strength = 0;
    if (password.length >= 8) strength++;
    if (/[A-Z]/.test(password)) strength++;
    if (/[a-z]/.test(password)) strength++;
    if (/\d/.test(password)) strength++;
    if (/[!@#$%^&*(),.?":{}|<>]/.test(password)) strength++;
    return strength;
  }

  getStepClass(step: number): string {
    const baseClass = 'w-8 h-8 rounded-full flex items-center justify-center text-sm font-medium transition-all duration-200';
    if (step < this.currentStep) {
      return `${baseClass} bg-green-500 text-white`;
    } else if (step === this.currentStep) {
      return `${baseClass} bg-purple-500 text-white`;
    } else {
      return `${baseClass} bg-gray-700 text-gray-400`;
    }
  }

  isFieldInvalid(field: string): boolean {
    const control = this.signupForm.get(field);
    return !!(control && control.invalid && (control.dirty || control.touched));
  }

  getFieldError(field: string): string {
    const control = this.signupForm.get(field);
    if (control?.errors) {
      if (control.errors['required']) return `${field} is required`;
      if (control.errors['email']) return 'Please enter a valid email address';
      if (control.errors['minlength']) return `Password must be at least 8 characters`;
      if (control.errors['weakPassword']) return 'Password must contain uppercase, lowercase, and numbers';
      if (control.errors['mismatch']) return 'Passwords do not match';
    }
    return '';
  }

  isStep1Valid(): boolean {
    return !!this.signupForm.get('firstName')?.valid && 
           !!this.signupForm.get('lastName')?.valid && 
           !!this.signupForm.get('email')?.valid;
  }

  isStep2Valid(): boolean {
    return !!this.signupForm.get('password')?.valid && 
           !!this.signupForm.get('confirmPassword')?.valid;
  }

  nextStep(): void {
    if (this.currentStep < 3) {
      this.currentStep++;
    }
  }

  prevStep(): void {
    if (this.currentStep > 1) {
      this.currentStep--;
    }
  }

  togglePassword(): void {
    this.showPassword = !this.showPassword;
  }

  toggleConfirmPassword(): void {
    this.showConfirmPassword = !this.showConfirmPassword;
  }

  onSubmit(): void {
    if (this.signupForm.valid && !this.loading) {
      this.loading = true;
      this.errorMessage = '';

      const signupData = {
        email: this.signupForm.get('email')?.value,
        password: this.signupForm.get('password')?.value,
        confirmPassword: this.signupForm.get('confirmPassword')?.value,
        firstName: this.signupForm.get('firstName')?.value,
        lastName: this.signupForm.get('lastName')?.value,
        phone: this.signupForm.get('phone')?.value,
        acceptTerms: this.signupForm.get('acceptTerms')?.value
      };

      this.authService.signupUser(signupData).subscribe({
        next: (response) => {
          this.loading = false;
          // Navigation is handled in AuthService
        },
        error: (error) => {
          this.loading = false;
          this.errorMessage = error.error?.message || 'Registration failed. Please try again.';
        }
      });
    }
  }

  // onGoogleLogin(): void {
  //   this.loading = true;
  //   this.authService.loginWithGoogle().subscribe({
  //     next: (response) => {
  //       this.loading = false;
  //     },
  //     error: (error) => {
  //       this.loading = false;
  //       this.errorMessage = error.error?.message || 'Google login failed. Please try again.';
  //     }
  //   });
  // }

  // onGithubLogin(): void {
  //   this.loading = true;
  //   this.authService.loginWithGithub().subscribe({
  //     next: (response) => {
  //       this.loading = false;
  //     },
  //     error: (error) => {
  //       this.loading = false;
  //       this.errorMessage = error.error?.message || 'GitHub login failed. Please try again.';
  //     }
  //   });
  // }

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
}
