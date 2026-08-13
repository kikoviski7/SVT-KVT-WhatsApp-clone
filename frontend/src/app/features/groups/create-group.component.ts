import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { UserSummary } from '../../core/models';
import { GroupApiService } from '../../core/group-api.service';
import { UserApiService } from '../../core/user-api.service';

@Component({
  selector: 'app-create-group',
  imports: [FormsModule, RouterLink],
  templateUrl: './create-group.component.html',
  styleUrl: './create-group.component.scss'
})
export class CreateGroupComponent implements OnInit {
  private readonly groupApi = inject(GroupApiService);
  private readonly userApi = inject(UserApiService);
  private readonly router = inject(Router);

  readonly users = signal<UserSummary[]>([]);
  readonly selectedIds = signal<Set<number>>(new Set());
  readonly error = signal<string | null>(null);
  readonly loading = signal(false);

  name = '';
  description = '';
  selectedFile: File | null = null;

  ngOnInit(): void {
    this.userApi.list().subscribe({
      next: (users) => this.users.set(users),
      error: (err) => this.error.set(err?.error?.detail || err?.error?.message || 'Could not load users.')
    });
  }

  toggleUser(userId: number): void {
    this.selectedIds.update((set) => {
      const next = new Set(set);
      if (next.has(userId)) {
        next.delete(userId);
      } else {
        next.add(userId);
      }
      return next;
    });
  }

  isSelected(userId: number): boolean {
    return this.selectedIds().has(userId);
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.selectedFile = input.files?.[0] ?? null;
  }

  create(): void {
    if (!this.name.trim()) {
      this.error.set('Group name is required.');
      return;
    }
    this.loading.set(true);
    this.error.set(null);
    this.groupApi
      .create(
        {
          name: this.name.trim(),
          description: this.description.trim() || undefined,
          memberIds: [...this.selectedIds()]
        },
        this.selectedFile
      )
      .subscribe({
        next: (conversation) => {
          this.loading.set(false);
          void this.router.navigate(['/conversations', conversation.id]);
        },
        error: (err) => {
          this.loading.set(false);
          this.error.set(err?.error?.detail || err?.error?.message || 'Could not create group.');
        }
      });
  }
}
