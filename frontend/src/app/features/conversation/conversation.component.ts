import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Conversation } from '../../core/models';
import { ConversationApiService } from '../../core/conversation-api.service';

@Component({
  selector: 'app-conversation',
  imports: [RouterLink],
  templateUrl: './conversation.component.html',
  styleUrl: './conversation.component.scss'
})
export class ConversationComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly conversationApi = inject(ConversationApiService);

  readonly conversation = signal<Conversation | null>(null);
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (!Number.isFinite(id)) {
      this.error.set('Invalid conversation id.');
      return;
    }

    this.conversationApi.getById(id).subscribe({
      next: (conversation) => this.conversation.set(conversation),
      error: (err) => this.error.set(err?.error?.message || err?.message || 'Failed to load conversation.')
    });
  }
}
