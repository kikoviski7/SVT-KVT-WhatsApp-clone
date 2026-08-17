import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { mediaUrl } from '../../core/media-url';
import { SessionService } from '../../core/session.service';
import { UserApiService } from '../../core/user-api.service';

@Component({
  selector: 'app-profile',
  imports: [FormsModule, RouterLink],
  templateUrl: './profile.component.html',
  styleUrl: './profile.component.scss'
})
export class ProfileComponent implements OnInit {
  private readonly userApi = inject(UserApiService);
  private readonly session = inject(SessionService);

  readonly error = signal<string | null>(null);
  readonly message = signal<string | null>(null);
  readonly loading = signal(false);
  readonly imagePreview = signal<string | null>(null);

  readonly passwordError = signal<string | null>(null);
  readonly passwordMessage = signal<string | null>(null);
  readonly passwordLoading = signal(false);

  firstName = '';
  lastName = '';
  phone = '';
  email = '';
  username = '';
  about = '';
  selectedFile: File | null = null;

  currentPassword = '';
  newPassword = '';
  confirmPassword = '';

  ngOnInit(): void {
    const cached = this.session.currentUser();
    if (cached) {
      this.applyUser(cached);
    }
    this.userApi.me().subscribe({
      next: (user) => {
        this.applyUser(user);
        this.session.updateUser(user);
      },
      error: (err) => {
        this.error.set(err?.error?.detail || err?.error?.message || 'Could not load profile.');
      }
    });
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0] ?? null;
    this.selectedFile = file;
    if (!file) {
      return;
    }
    const reader = new FileReader();
    reader.onload = () => this.imagePreview.set(String(reader.result));
    reader.readAsDataURL(file);
  }

  save(): void {
    this.loading.set(true);
    this.error.set(null);
    this.message.set(null);

    this.userApi
      .updateProfile(
        {
          firstName: this.firstName.trim(),
          lastName: this.lastName.trim(),
          phone: this.phone.trim(),
          email: this.email.trim(),
          about: this.about.trim()
        },
        this.selectedFile
      )
      .subscribe({
        next: (user) => {
          this.loading.set(false);
          this.selectedFile = null;
          this.applyUser(user);
          this.session.updateUser(user);
          this.message.set('Profile updated.');
        },
        error: (err) => {
          this.loading.set(false);
          this.error.set(err?.error?.detail || err?.error?.message || 'Could not update profile.');
        }
      });
  }

  changePassword(): void {
    this.passwordError.set(null);
    this.passwordMessage.set(null);

    if (this.newPassword.length < 6) {
      this.passwordError.set('New password must be at least 6 characters.');
      return;
    }
    if (this.newPassword !== this.confirmPassword) {
      this.passwordError.set('New passwords do not match.');
      return;
    }

    this.passwordLoading.set(true);
    this.userApi.changePassword(this.currentPassword, this.newPassword).subscribe({
      next: () => {
        this.passwordLoading.set(false);
        this.currentPassword = '';
        this.newPassword = '';
        this.confirmPassword = '';
        this.passwordMessage.set('Password changed. A confirmation email was sent if mail is available.');
      },
      error: (err) => {
        this.passwordLoading.set(false);
        this.passwordError.set(
          err?.error?.detail || err?.error?.message || 'Could not change password.'
        );
      }
    });
  }

  private applyUser(user: {
    username: string;
    firstName: string;
    lastName: string;
    phone: string;
    email: string;
    about: string | null;
    profileImagePath: string | null;
  }): void {
    this.username = user.username;
    this.firstName = user.firstName;
    this.lastName = user.lastName;
    this.phone = user.phone;
    this.email = user.email;
    this.about = user.about || 'Hey there! I am using SitApp.';
    this.imagePreview.set(mediaUrl(user.profileImagePath));
  }
}
