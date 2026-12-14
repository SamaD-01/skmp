import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, Output } from '@angular/core';

@Component({
  selector: 'app-oauth-buttons',
  imports: [CommonModule],
  templateUrl: './oauth-buttons.html',
  styleUrl: './oauth-buttons.css'
})
export class OauthButtons {
  @Input() loading: boolean = false;
  @Input() showDivider: boolean = true;
  @Output() googleLogin = new EventEmitter<void>();
  @Output() githubLogin = new EventEmitter<void>();

  onGoogleLogin(): void {
    this.googleLogin.emit();
  }

  onGithubLogin(): void {
    this.githubLogin.emit();
  }
}
