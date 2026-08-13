import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthApiService } from '../../core/auth-api.service';
import { SessionService } from '../../core/session.service';

@Component({
  selector: 'app-login',
  imports: [FormsModule, RouterLink],
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss'
})
export class LoginComponent {
  private readonly authApi = inject(AuthApiService);
  private readonly session = inject(SessionService);
  private readonly router = inject(Router);

  readonly error = signal<string | null>(null);
  readonly loading = signal(false);

  username = '';
  password = '';

  submit(): void {
    if (!this.username.trim() || !this.password) {
      this.error.set('Enter username and password.');
      return;
    }

    this.loading.set(true);
    this.error.set(null);
    this.authApi.login(this.username.trim(), this.password).subscribe({
      next: (res) => {
        this.session.setSession(res.token, res.user);
        this.loading.set(false);
        void this.router.navigate(['/']);
      },
      error: (err) => {
        this.loading.set(false);
        this.error.set(err?.error?.detail || err?.error?.message || 'Login failed.');
      }
    });
  }
}
