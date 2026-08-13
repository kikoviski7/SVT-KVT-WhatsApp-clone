import { Component, OnInit, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { StarredMessageItem } from '../../core/models';
import { ConversationApiService } from '../../core/conversation-api.service';

@Component({
  selector: 'app-starred-messages',
  imports: [RouterLink],
  templateUrl: './starred-messages.component.html',
  styleUrl: './starred-messages.component.scss'
})
export class StarredMessagesComponent implements OnInit {
  private readonly conversationApi = inject(ConversationApiService);
  private readonly router = inject(Router);

  readonly items = signal<StarredMessageItem[]>([]);
  readonly error = signal<string | null>(null);
  readonly loading = signal(false);

  ngOnInit(): void {
    this.load();
  }

  openConversation(item: StarredMessageItem): void {
    void this.router.navigate(['/conversations', item.message.conversationId]);
  }

  unstar(item: StarredMessageItem, event: Event): void {
    event.stopPropagation();
    this.conversationApi.unstarMessage(item.message.conversationId, item.message.id).subscribe({
      next: () => this.items.update((list) => list.filter((x) => x.id !== item.id)),
      error: (err) => {
        this.error.set(err?.error?.detail || err?.error?.message || 'Could not unstar message.');
      }
    });
  }

  formatTime(iso: string): string {
    return new Date(iso).toLocaleString([], {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit'
    });
  }

  private load(): void {
    this.loading.set(true);
    this.conversationApi.listStarredMessages().subscribe({
      next: (items) => {
        this.items.set(items);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.error.set(err?.error?.detail || err?.error?.message || 'Could not load starred messages.');
      }
    });
  }
}
