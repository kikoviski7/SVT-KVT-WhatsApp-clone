import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { filter, interval } from 'rxjs';
import { Conversation } from '../../core/models';
import { ConversationApiService } from '../../core/conversation-api.service';
import { mediaUrl } from '../../core/media-url';
import { POLL_INTERVAL_MS } from '../../core/polling';
import { RealtimeService } from '../../core/realtime.service';
import { SessionService } from '../../core/session.service';

@Component({
  selector: 'app-chat-list',
  imports: [RouterLink, FormsModule],
  templateUrl: './chat-list.component.html',
  styleUrl: './chat-list.component.scss'
})
export class ChatListComponent implements OnInit {
  private readonly conversationApi = inject(ConversationApiService);
  private readonly session = inject(SessionService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private readonly realtime = inject(RealtimeService);

  readonly conversations = signal<Conversation[]>([]);
  readonly error = signal<string | null>(null);
  readonly loading = signal(false);
  readonly currentUser = this.session.currentUser;

  activeFrom = '';
  activeTo = '';

  ngOnInit(): void {
    this.loadConversations(false);
    this.realtime.watchConversationUpdates()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.loadConversations(true));

    // Fallback while WebSocket reconnects
    interval(POLL_INTERVAL_MS * 5)
      .pipe(
        filter(() => typeof document === 'undefined' || document.visibilityState === 'visible'),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe(() => this.loadConversations(true));
  }

  logout(): void {
    this.realtime.disconnect();
    this.session.clearSession();
    void this.router.navigate(['/login']);
  }

  applyFilters(): void {
    this.loadConversations(false);
  }

  clearFilters(): void {
    this.activeFrom = '';
    this.activeTo = '';
    this.loadConversations(false);
  }

  openConversation(conversation: Conversation): void {
    void this.router.navigate(['/conversations', conversation.id]);
  }

  title(conversation: Conversation): string {
    if (conversation.type === 'GROUP') {
      return conversation.groupName || `Group #${conversation.id}`;
    }
    const other = conversation.otherParticipant;
    return other ? `${other.firstName} ${other.lastName}` : `Chat #${conversation.id}`;
  }

  initials(conversation: Conversation): string {
    if (conversation.type === 'GROUP') {
      const name = conversation.groupName || 'G';
      return name.charAt(0).toUpperCase();
    }
    const other = conversation.otherParticipant;
    if (!other) {
      return '?';
    }
    return `${other.firstName.charAt(0)}${other.lastName.charAt(0)}`.toUpperCase();
  }

  avatarUrl(conversation: Conversation): string | null {
    if (conversation.type === 'GROUP') {
      return mediaUrl(conversation.groupImagePath);
    }
    return mediaUrl(conversation.otherParticipant?.profileImagePath);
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

  private loadConversations(silent: boolean): void {
    if (!silent) {
      this.loading.set(true);
      this.error.set(null);
    }
    this.conversationApi
      .list({
        activeFrom: this.activeFrom ? `${this.activeFrom}T00:00:00Z` : null,
        activeTo: this.activeTo ? `${this.activeTo}T23:59:59Z` : null
      })
      .subscribe({
        next: (conversations) => {
          this.conversations.set(conversations);
          this.loading.set(false);
        },
        error: (err) => {
          this.loading.set(false);
          if (!silent) {
            this.error.set(err?.error?.detail || err?.error?.message || 'Could not load chats.');
          }
        }
      });
  }
}
