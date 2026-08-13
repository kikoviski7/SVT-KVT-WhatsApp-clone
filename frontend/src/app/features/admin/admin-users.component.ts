import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AdminUser } from '../../core/models';
import { AdminApiService } from '../../core/admin-api.service';

@Component({
  selector: 'app-admin-users',
  imports: [RouterLink, FormsModule],
  templateUrl: './admin-users.component.html',
  styleUrl: './admin-users.component.scss'
})
export class AdminUsersComponent implements OnInit {
  private readonly adminApi = inject(AdminApiService);

  readonly users = signal<AdminUser[]>([]);
  readonly error = signal<string | null>(null);
  readonly info = signal<string | null>(null);
  readonly loading = signal(false);

  blockReason = '';
  blockUntil = '';
  selectedUserId: number | null = null;

  ngOnInit(): void {
    this.reload();
  }

  startBlock(user: AdminUser): void {
    this.selectedUserId = user.id;
    this.blockReason = '';
    this.blockUntil = '';
  }

  cancelBlock(): void {
    this.selectedUserId = null;
    this.blockReason = '';
    this.blockUntil = '';
  }

  confirmBlock(): void {
    if (this.selectedUserId == null || !this.blockReason.trim()) {
      this.error.set('Block reason is required.');
      return;
    }

    const until = this.blockUntil ? new Date(`${this.blockUntil}T23:59:59Z`).toISOString() : null;
    this.adminApi.blockUser(this.selectedUserId, this.blockReason.trim(), until).subscribe({
      next: (user) => {
        this.info.set(`Blocked ${user.username}`);
        this.cancelBlock();
        this.reload();
      },
      error: (err) => this.error.set(err?.error?.detail || err?.error?.message || 'Block failed.')
    });
  }

  unblock(user: AdminUser): void {
    this.adminApi.unblockUser(user.id).subscribe({
      next: () => {
        this.info.set(`Unblocked ${user.username}`);
        this.reload();
      },
      error: (err) => this.error.set(err?.error?.detail || err?.error?.message || 'Unblock failed.')
    });
  }

  formatDate(iso: string | null): string {
    if (!iso) {
      return '—';
    }
    return new Date(iso).toLocaleString([], {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit'
    });
  }

  private reload(): void {
    this.loading.set(true);
    this.error.set(null);
    this.adminApi.listUsers().subscribe({
      next: (users) => {
        this.users.set(users.filter((u) => u.role !== 'SYSTEM_ADMIN'));
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.error.set(err?.error?.detail || err?.error?.message || 'Could not load users.');
      }
    });
  }
}
