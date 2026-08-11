import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../environments/environment';
import { UserSummary } from '../../core/models';
import { ConversationApiService } from '../../core/conversation-api.service';
import { SessionService } from '../../core/session.service';
import { UserApiService } from '../../core/user-api.service';

@Component({
  selector: 'app-user-search',
  imports: [FormsModule],
  templateUrl: './user-search.component.html',
  styleUrl: './user-search.component.scss'
})
export class UserSearchComponent implements OnInit {
  private readonly userApi = inject(UserApiService);
  private readonly conversationApi = inject(ConversationApiService);
  private readonly session = inject(SessionService);
  private readonly router = inject(Router);
  private readonly http = inject(HttpClient);

  readonly seedUsers = signal<UserSummary[]>([]);
  readonly results = signal<UserSummary[]>([]);
  readonly error = signal<string | null>(null);
  readonly loading = signal(false);

  query = '';
  selectedUserId: number | null = this.session.currentUserId();

  ngOnInit(): void {
    this.http.get<UserSummary[]>(`${environment.apiUrl}/dev/approved-users`).subscribe({
      next: (users) => this.seedUsers.set(users),
      error: () => this.error.set('Could not load users. Is the backend running?')
    });
  }

  onSelectCurrentUser(): void {
    if (this.selectedUserId == null) {
      this.session.setCurrentUserId(null);
      return;
    }
    this.session.setCurrentUserId(this.selectedUserId);
    this.error.set(null);
    this.results.set([]);
  }

  search(): void {
    if (this.session.currentUserId() == null) {
      this.error.set('Select a current user first (temporary until login exists).');
      return;
    }

    const q = this.query.trim();
    if (!q) {
      this.error.set('Enter a search query.');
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
        this.error.set(err?.error?.message || err?.message || 'Search failed.');
      }
    });
  }

  openConversation(user: UserSummary): void {
    this.conversationApi.openOrGetDirect(user.id).subscribe({
      next: (conversation) => {
        void this.router.navigate(['/conversations', conversation.id]);
      },
      error: (err) => {
        this.error.set(err?.error?.message || err?.message || 'Could not open conversation.');
      }
    });
  }
}
