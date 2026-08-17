import { AfterViewChecked, Component, DestroyRef, ElementRef, OnInit, ViewChild, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { filter, interval } from 'rxjs';
import { ChatMessage, Conversation } from '../../core/models';
import { ConversationApiService } from '../../core/conversation-api.service';
import { mediaUrl } from '../../core/media-url';
import { POLL_INTERVAL_MS } from '../../core/polling';
import { SessionService } from '../../core/session.service';

@Component({
  selector: 'app-conversation',
  imports: [RouterLink, FormsModule],
  templateUrl: './conversation.component.html',
  styleUrl: './conversation.component.scss'
})
export class ConversationComponent implements OnInit, AfterViewChecked {
  @ViewChild('scrollArea') private scrollArea?: ElementRef<HTMLElement>;

  private readonly route = inject(ActivatedRoute);
  private readonly conversationApi = inject(ConversationApiService);
  private readonly session = inject(SessionService);
  private readonly destroyRef = inject(DestroyRef);

  readonly conversation = signal<Conversation | null>(null);
  readonly messages = signal<ChatMessage[]>([]);
  readonly otherChats = signal<Conversation[]>([]);
  readonly error = signal<string | null>(null);
  readonly sending = signal(false);
  readonly replyTo = signal<ChatMessage | null>(null);
  readonly forwardingMessage = signal<ChatMessage | null>(null);

  readonly reactionEmojis = ['👍', '❤️', '😂', '😮', '😢', '🙏'];

  draft = '';
  messageQuery = '';
  private shouldStickToBottom = true;
  private conversationId = 0;

  ngOnInit(): void {
    this.conversationId = Number(this.route.snapshot.paramMap.get('id'));
    if (!Number.isFinite(this.conversationId)) {
      this.error.set('Invalid conversation.');
      return;
    }

    if (!this.session.isLoggedIn()) {
      this.error.set('Please sign in first.');
      return;
    }

    this.conversationApi.getById(this.conversationId).subscribe({
      next: (conversation) => {
        this.conversation.set(conversation);
        this.reloadMessages(true);
      },
      error: (err) => this.error.set(err?.error?.detail || err?.error?.message || 'Failed to load chat.')
    });

    this.conversationApi.list().subscribe({
      next: (chats) => {
        this.otherChats.set(chats.filter((c) => c.id !== this.conversationId));
      }
    });

    interval(POLL_INTERVAL_MS)
      .pipe(
        filter(() => typeof document === 'undefined' || document.visibilityState === 'visible'),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe(() => {
        if (this.messageQuery.trim()) {
          return;
        }
        this.reloadMessages(false, true);
        this.conversationApi.getById(this.conversationId).subscribe({
          next: (conversation) => this.conversation.set(conversation)
        });
      });
  }

  ngAfterViewChecked(): void {
    if (this.shouldStickToBottom) {
      this.scrollToBottom();
      this.shouldStickToBottom = false;
    }
  }

  isMine(message: ChatMessage): boolean {
    return message.senderId != null && message.senderId === this.session.currentUserId();
  }

  formatTime(iso: string): string {
    const date = new Date(iso);
    return date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
  }

  searchMessages(): void {
    this.reloadMessages(false);
  }

  clearSearch(): void {
    this.messageQuery = '';
    this.reloadMessages(true);
  }

  startReply(message: ChatMessage): void {
    this.replyTo.set(message);
    this.forwardingMessage.set(null);
  }

  cancelReply(): void {
    this.replyTo.set(null);
  }

  startForward(message: ChatMessage): void {
    this.forwardingMessage.set(message);
    this.replyTo.set(null);
  }

  cancelForward(): void {
    this.forwardingMessage.set(null);
  }

  confirmForward(targetConversationId: number): void {
    const message = this.forwardingMessage();
    if (!message) {
      return;
    }
    this.conversationApi.forwardMessage(this.conversationId, message.id, targetConversationId).subscribe({
      next: () => {
        this.forwardingMessage.set(null);
        if (targetConversationId === this.conversationId) {
          this.reloadMessages(true);
        }
      },
      error: (err) => {
        this.error.set(err?.error?.detail || err?.error?.message || 'Could not forward message.');
      }
    });
  }

  chatTitle(chat: Conversation): string {
    if (chat.type === 'GROUP') {
      return chat.groupName || `Group #${chat.id}`;
    }
    const other = chat.otherParticipant;
    return other ? `${other.firstName} ${other.lastName}` : `Chat #${chat.id}`;
  }

  toggleReaction(message: ChatMessage, emoji: string): void {
    const existing = message.reactions.find((r) => r.emoji === emoji && r.reactedByMe);
    const request$ = existing
      ? this.conversationApi.removeReaction(this.conversationId, message.id)
      : this.conversationApi.reactToMessage(this.conversationId, message.id, emoji);

    request$.subscribe({
      next: (updated) => this.replaceMessage(updated),
      error: (err) => {
        this.error.set(err?.error?.detail || err?.error?.message || 'Could not update reaction.');
      }
    });
  }

  toggleStar(message: ChatMessage): void {
    const request$ = message.starred
      ? this.conversationApi.unstarMessage(this.conversationId, message.id)
      : this.conversationApi.starMessage(this.conversationId, message.id);

    request$.subscribe({
      next: (updated) => this.replaceMessage(updated),
      error: (err) => {
        this.error.set(err?.error?.detail || err?.error?.message || 'Could not update star.');
      }
    });
  }

  send(): void {
    const content = this.draft.trim();
    if (!content || this.sending()) {
      return;
    }

    this.sending.set(true);
    this.error.set(null);
    const replyId = this.replyTo()?.id ?? null;
    this.conversationApi.sendMessage(this.conversationId, content, replyId).subscribe({
      next: (message) => {
        if (!this.messageQuery.trim()) {
          this.messages.update((list) => [...list, message]);
        } else {
          this.reloadMessages(false);
        }
        this.draft = '';
        this.replyTo.set(null);
        this.sending.set(false);
        this.shouldStickToBottom = true;
      },
      error: (err) => {
        this.sending.set(false);
        this.error.set(err?.error?.detail || err?.error?.message || 'Could not send message.');
      }
    });
  }

  title(): string {
    const conversation = this.conversation();
    if (conversation?.type === 'GROUP') {
      return conversation.groupName || 'Group';
    }
    const other = conversation?.otherParticipant;
    return other ? `${other.firstName} ${other.lastName}` : 'Chat';
  }

  initials(): string {
    const conversation = this.conversation();
    if (conversation?.type === 'GROUP') {
      return (conversation.groupName || 'G').charAt(0).toUpperCase();
    }
    const other = conversation?.otherParticipant;
    if (!other) {
      return '?';
    }
    return `${other.firstName.charAt(0)}${other.lastName.charAt(0)}`.toUpperCase();
  }

  avatarUrl(): string | null {
    const conversation = this.conversation();
    if (conversation?.type === 'GROUP') {
      return mediaUrl(conversation.groupImagePath);
    }
    return mediaUrl(conversation?.otherParticipant?.profileImagePath);
  }

  private replaceMessage(updated: ChatMessage): void {
    this.messages.update((list) => list.map((m) => (m.id === updated.id ? updated : m)));
  }

  private reloadMessages(stickToBottom = true, fromPoll = false): void {
    this.conversationApi.listMessages(this.conversationId, this.messageQuery).subscribe({
      next: (messages) => {
        const previous = this.messages();
        const lastPrevId = previous.length ? previous[previous.length - 1].id : null;
        const lastNextId = messages.length ? messages[messages.length - 1].id : null;
        const grew = messages.length > previous.length || lastPrevId !== lastNextId;

        this.messages.set(messages);
        const shouldStick =
          (stickToBottom && !this.messageQuery.trim()) ||
          (fromPoll && grew && !this.messageQuery.trim() && this.isNearBottom());
        this.shouldStickToBottom = shouldStick;
      },
      error: (err) => {
        if (!fromPoll) {
          this.error.set(err?.error?.detail || err?.error?.message || 'Failed to load messages.');
        }
      }
    });
  }

  private isNearBottom(): boolean {
    const el = this.scrollArea?.nativeElement;
    if (!el) {
      return true;
    }
    return el.scrollHeight - el.scrollTop - el.clientHeight < 80;
  }

  private scrollToBottom(): void {
    const el = this.scrollArea?.nativeElement;
    if (el) {
      el.scrollTop = el.scrollHeight;
    }
  }
}
