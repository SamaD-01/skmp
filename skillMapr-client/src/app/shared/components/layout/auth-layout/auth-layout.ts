import { Component, Input } from '@angular/core';

@Component({
  selector: 'app-auth-layout',
  imports: [],
  templateUrl: './auth-layout.html',
  styleUrl: './auth-layout.css'
})
export class AuthLayout {
  @Input() subtitle: string = 'Manage skills, validate expertise, optimize projects';
}
