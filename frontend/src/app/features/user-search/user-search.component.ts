import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { UserSummary } from '../../core/models';
import { ConversationApiService } from '../../core/conversation-api.service';
import { mediaUrl } from '../../core/media-url';
import { SessionService } from '../../core/session.service';
import { UserApiService } from '../../core/user-api.service';

@Component({
  selector: 'app-user-search',
  imports: [FormsModule, RouterLink],
  templateUrl: './user-search.component.html',
  styleUrl: './user-search.component.scss'
})
export class UserSearchComponent implements OnInit {
  private readonly userApi = inject(UserApiService);
  private readonly conversationApi = inject(ConversationApiService);
  private readonly session = inject(SessionService);
  private readonly router = inject(Router);

  readonly results = signal<UserSummary[]>([]);
  readonly error = signal<string | null>(null);
  readonly loading = signal(false);
  readonly currentUser = this.session.currentUser;

  query = '';
  activeFrom = '';
  activeTo = '';
  /** '' | 'true' | 'false' */
  hasProfileImage: '' | 'true' | 'false' = '';

  ngOnInit(): void {
    if (!this.session.isLoggedIn()) {
      void this.router.navigate(['/login']);
    }
  }

  search(): void {
    const q = this.query.trim();
    const hasProfileImage =
      this.hasProfileImage === '' ? null : this.hasProfileImage === 'true';
    const activeFrom = this.toStartOfDayIso(this.activeFrom);
    const activeTo = this.toEndOfDayIso(this.activeTo);

    if (!q && hasProfileImage === null && !activeFrom && !activeTo) {
      this.error.set('Type a search query or set at least one filter.');
      return;
    }

    this.loading.set(true);
    this.error.set(null);
    this.userApi
      .search({
        query: q,
        hasProfileImage,
        activeFrom,
        activeTo
      })
      .subscribe({
        next: (users) => {
          this.results.set(users);
          this.loading.set(false);
        },
        error: (err) => {
          this.loading.set(false);
          this.error.set(err?.error?.detail || err?.error?.message || 'Search failed.');
        }
      });
  }

  openConversation(user: UserSummary): void {
    this.conversationApi.openOrGetDirect(user.id).subscribe({
      next: (conversation) => void this.router.navigate(['/conversations', conversation.id]),
      error: (err) => {
        this.error.set(err?.error?.detail || err?.error?.message || 'Could not open chat.');
      }
    });
  }

  initials(user: UserSummary): string {
    return `${user.firstName.charAt(0)}${user.lastName.charAt(0)}`.toUpperCase();
  }

  avatarUrl(user: UserSummary): string | null {
    return mediaUrl(user.profileImagePath);
  }

  formatActivity(iso: string | null): string {
    if (!iso) {
      return 'No activity yet';
    }
    return `Active ${new Date(iso).toLocaleString([], {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit'
    })}`;
  }

  private toStartOfDayIso(dateValue: string): string | null {
    if (!dateValue) {
      return null;
    }
    return `${dateValue}T00:00:00Z`;
  }

  private toEndOfDayIso(dateValue: string): string | null {
    if (!dateValue) {
      return null;
    }
    return `${dateValue}T23:59:59Z`;
  }
}
