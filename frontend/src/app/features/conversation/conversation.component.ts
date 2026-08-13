import { AfterViewChecked, Component, ElementRef, OnInit, ViewChild, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ChatMessage, Conversation } from '../../core/models';
import { ConversationApiService } from '../../core/conversation-api.service';
import { mediaUrl } from '../../core/media-url';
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

  readonly conversation = signal<Conversation | null>(null);
  readonly messages = signal<ChatMessage[]>([]);
  readonly error = signal<string | null>(null);
  readonly sending = signal(false);

  draft = '';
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
        this.reloadMessages();
      },
      error: (err) => this.error.set(err?.error?.detail || err?.error?.message || 'Failed to load chat.')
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

  send(): void {
    const content = this.draft.trim();
    if (!content || this.sending()) {
      return;
    }

    this.sending.set(true);
    this.error.set(null);
    this.conversationApi.sendMessage(this.conversationId, content).subscribe({
      next: (message) => {
        this.messages.update((list) => [...list, message]);
        this.draft = '';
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
    const other = this.conversation()?.otherParticipant;
    return other ? `${other.firstName} ${other.lastName}` : 'Chat';
  }

  initials(): string {
    const other = this.conversation()?.otherParticipant;
    if (!other) {
      return '?';
    }
    return `${other.firstName.charAt(0)}${other.lastName.charAt(0)}`.toUpperCase();
  }

  avatarUrl(): string | null {
    return mediaUrl(this.conversation()?.otherParticipant?.profileImagePath);
  }

  private reloadMessages(): void {
    this.conversationApi.listMessages(this.conversationId).subscribe({
      next: (messages) => {
        this.messages.set(messages);
        this.shouldStickToBottom = true;
      },
      error: (err) => this.error.set(err?.error?.detail || err?.error?.message || 'Failed to load messages.')
    });
  }

  private scrollToBottom(): void {
    const el = this.scrollArea?.nativeElement;
    if (el) {
      el.scrollTop = el.scrollHeight;
    }
  }
}
