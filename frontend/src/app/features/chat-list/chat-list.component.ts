import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../environments/environment';
import { Conversation, UserSummary } from '../../core/models';
import { ConversationApiService } from '../../core/conversation-api.service';
import { SessionService } from '../../core/session.service';

@Component({
  selector: 'app-chat-list',
  imports: [FormsModule, RouterLink],
  templateUrl: './chat-list.component.html',
  styleUrl: './chat-list.component.scss'
})
export class ChatListComponent implements OnInit {
  private readonly conversationApi = inject(ConversationApiService);
  private readonly session = inject(SessionService);
  private readonly router = inject(Router);
  private readonly http = inject(HttpClient);

  readonly seedUsers = signal<UserSummary[]>([]);
  readonly conversations = signal<Conversation[]>([]);
  readonly error = signal<string | null>(null);
  readonly loading = signal(false);

  selectedUserId: number | null = this.session.currentUserId();

  ngOnInit(): void {
    this.http.get<UserSummary[]>(`${environment.apiUrl}/dev/approved-users`).subscribe({
      next: (users) => this.seedUsers.set(users),
      error: () => this.error.set('Backend is not running.')
    });

    if (this.selectedUserId != null) {
      this.loadConversations();
    }
  }

  onSelectCurrentUser(): void {
    this.session.setCurrentUserId(this.selectedUserId);
    this.error.set(null);
    if (this.selectedUserId == null) {
      this.conversations.set([]);
      return;
    }
    this.loadConversations();
  }

  openConversation(conversation: Conversation): void {
    void this.router.navigate(['/conversations', conversation.id]);
  }

  title(conversation: Conversation): string {
    const other = conversation.otherParticipant;
    return other ? `${other.firstName} ${other.lastName}` : `Chat #${conversation.id}`;
  }

  initials(conversation: Conversation): string {
    const other = conversation.otherParticipant;
    if (!other) {
      return '?';
    }
    return `${other.firstName.charAt(0)}${other.lastName.charAt(0)}`.toUpperCase();
  }

  formatTime(iso: string | null): string {
    if (!iso) {
      return '';
    }
    const date = new Date(iso);
    const now = new Date();
    const sameDay = date.toDateString() === now.toDateString();
    return sameDay
      ? date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
      : date.toLocaleDateString([], { day: '2-digit', month: '2-digit' });
  }

  private loadConversations(): void {
    this.loading.set(true);
    this.conversationApi.list().subscribe({
      next: (conversations) => {
        this.conversations.set(conversations);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.error.set(err?.error?.detail || err?.error?.message || 'Could not load chats.');
      }
    });
  }
}
