import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { AuthService } from '../../../../core/services/auth.service';

@Component({
  selector: 'app-oauth2-success',
  imports: [],
  templateUrl: './oauth2-success.html',
  styleUrls: ['./oauth2-success.css']
})
export class Oauth2SuccessComponent implements OnInit {
  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private authService: AuthService
  ) {}

  ngOnInit(): void {
    // Get token from URL parameters
    this.route.queryParams.subscribe(params => {
      const token = params['token'];
      const error = params['error'];

      if (error) {
        this.router.navigate(['/auth/login'], { 
          queryParams: { error: 'OAuth2 authentication failed' } 
        });
        return;
      }

      if (token) {
        try {
          // Decode token to get user info
          const payload = JSON.parse(atob(token.split('.')[1]));
          
          const user = {
            id: payload.userId?.toString() || payload.companyId?.toString(),
            email: payload.sub,
            name: payload.fullName || payload.companyName,
            role: payload.role,
            company: payload.companyName
          };

          // Store authentication data
          localStorage.setItem('auth_token', token);
          localStorage.setItem('current_user', JSON.stringify(user));

          // Redirect based on role
          this.redirectAfterLogin(payload.role);
        } catch (error) {
          console.error('Error processing OAuth2 token:', error);
          this.router.navigate(['/auth/login'], { 
            queryParams: { error: 'Invalid authentication token' } 
          });
        }
      } else {
        this.router.navigate(['/auth/login'], { 
          queryParams: { error: 'No authentication token received' } 
        });
      }
    });
  }

  private redirectAfterLogin(role: string): void {
    switch (role) {
      case 'SUPER_ADMIN':
        this.router.navigate(['/admin/dashboard']);
        break;
      case 'COMPANY_ADMIN':
        this.router.navigate(['/corp/dashboard']);
        break;
      case 'USER':
      default:
        this.router.navigate(['/dashboard']);
        break;
    }
  }
}
