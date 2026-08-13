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

  ngOnInit(): void {
    if (!this.session.isLoggedIn()) {
      void this.router.navigate(['/login']);
    }
  }

  search(): void {
    const q = this.query.trim();
    if (!q) {
      this.error.set('Type a name, username, or phone.');
      return;
    }

    this.loading.set(true);
    this.error.set(null);
    this.userApi.search(q).subscribe({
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
}
