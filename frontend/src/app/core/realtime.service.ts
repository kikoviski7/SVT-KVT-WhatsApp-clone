import { Injectable, inject } from '@angular/core';
import { Client, IMessage, StompSubscription } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { Observable, Subject } from 'rxjs';
import { environment } from '../../environments/environment';
import { ChatMessage } from './models';
import { SessionService } from './session.service';

export interface ConversationUpdatedEvent {
  conversationId: number;
}

@Injectable({ providedIn: 'root' })
export class RealtimeService {
  private readonly session = inject(SessionService);
  private client: Client | null = null;
  private readonly messageSubjects = new Map<number, Subject<ChatMessage>>();
  private readonly conversationSubscriptions = new Map<number, StompSubscription>();
  private userSubscription: StompSubscription | null = null;
  private readonly conversationUpdated$ = new Subject<ConversationUpdatedEvent>();

  connect(): void {
    const token = this.session.token();
    if (!token || (this.client && this.client.active)) {
      return;
    }

    const client = new Client({
      webSocketFactory: () => new SockJS(environment.wsUrl) as WebSocket,
      connectHeaders: {
        Authorization: `Bearer ${token}`
      },
      reconnectDelay: 4000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      onConnect: () => {
        this.resubscribeAll();
      }
    });

    this.client = client;
    client.activate();
  }

  disconnect(): void {
    this.conversationSubscriptions.forEach((sub) => sub.unsubscribe());
    this.conversationSubscriptions.clear();
    this.userSubscription?.unsubscribe();
    this.userSubscription = null;
    if (this.client) {
      void this.client.deactivate();
      this.client = null;
    }
  }

  watchConversation(conversationId: number): Observable<ChatMessage> {
    this.connect();
    let subject = this.messageSubjects.get(conversationId);
    if (!subject) {
      subject = new Subject<ChatMessage>();
      this.messageSubjects.set(conversationId, subject);
    }
    this.ensureConversationSubscription(conversationId);
    return subject.asObservable();
  }

  watchConversationUpdates(): Observable<ConversationUpdatedEvent> {
    this.connect();
    this.ensureUserSubscription();
    return this.conversationUpdated$.asObservable();
  }

  private resubscribeAll(): void {
    this.conversationSubscriptions.clear();
    this.userSubscription = null;
    for (const conversationId of this.messageSubjects.keys()) {
      this.ensureConversationSubscription(conversationId);
    }
    this.ensureUserSubscription();
  }

  private ensureConversationSubscription(conversationId: number): void {
    if (!this.client?.connected || this.conversationSubscriptions.has(conversationId)) {
      return;
    }
    const subject = this.messageSubjects.get(conversationId);
    if (!subject) {
      return;
    }
    const sub = this.client.subscribe(`/topic/conversations.${conversationId}`, (frame: IMessage) => {
      subject.next(JSON.parse(frame.body) as ChatMessage);
    });
    this.conversationSubscriptions.set(conversationId, sub);
  }

  private ensureUserSubscription(): void {
    const userId = this.session.currentUserId();
    if (!this.client?.connected || userId == null || this.userSubscription) {
      return;
    }
    this.userSubscription = this.client.subscribe(`/topic/users.${userId}`, (frame: IMessage) => {
      this.conversationUpdated$.next(JSON.parse(frame.body) as ConversationUpdatedEvent);
    });
  }
}
