import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { PendingRegistration } from '../../core/models';
import { AdminApiService } from '../../core/admin-api.service';

@Component({
  selector: 'app-admin-registrations',
  imports: [RouterLink],
  templateUrl: './admin-registrations.component.html',
  styleUrl: './admin-registrations.component.scss'
})
export class AdminRegistrationsComponent implements OnInit {
  private readonly adminApi = inject(AdminApiService);

  readonly pending = signal<PendingRegistration[]>([]);
  readonly error = signal<string | null>(null);
  readonly info = signal<string | null>(null);
  readonly loading = signal(false);

  ngOnInit(): void {
    this.reload();
  }

  approve(user: PendingRegistration): void {
    this.adminApi.approve(user.id).subscribe({
      next: () => {
        this.info.set(`Approved ${user.username}`);
        this.reload();
      },
      error: (err) => this.error.set(err?.error?.detail || err?.error?.message || 'Approve failed.')
    });
  }

  reject(user: PendingRegistration): void {
    this.adminApi.reject(user.id).subscribe({
      next: () => {
        this.info.set(`Rejected ${user.username}`);
        this.reload();
      },
      error: (err) => this.error.set(err?.error?.detail || err?.error?.message || 'Reject failed.')
    });
  }

  private reload(): void {
    this.loading.set(true);
    this.error.set(null);
    this.adminApi.listPending().subscribe({
      next: (items) => {
        this.pending.set(items);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.error.set(err?.error?.detail || err?.error?.message || 'Could not load pending registrations.');
      }
    });
  }
}
