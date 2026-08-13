import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthApiService } from '../../core/auth-api.service';

@Component({
  selector: 'app-register',
  imports: [FormsModule, RouterLink],
  templateUrl: './register.component.html',
  styleUrl: './register.component.scss'
})
export class RegisterComponent {
  private readonly authApi = inject(AuthApiService);
  private readonly router = inject(Router);

  readonly error = signal<string | null>(null);
  readonly message = signal<string | null>(null);
  readonly loading = signal(false);

  username = '';
  password = '';
  firstName = '';
  lastName = '';
  phone = '';
  email = '';

  submit(): void {
    this.loading.set(true);
    this.error.set(null);
    this.message.set(null);

    this.authApi
      .register({
        username: this.username.trim(),
        password: this.password,
        firstName: this.firstName.trim(),
        lastName: this.lastName.trim(),
        phone: this.phone.trim(),
        email: this.email.trim()
      })
      .subscribe({
        next: (res) => {
          this.loading.set(false);
          this.message.set(res.message);
          setTimeout(() => void this.router.navigate(['/login']), 1500);
        },
        error: (err) => {
          this.loading.set(false);
          this.error.set(err?.error?.detail || err?.error?.message || 'Registration failed.');
        }
      });
  }
}
