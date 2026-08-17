import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { ChatMessage, Conversation, StarredMessageItem } from './models';

@Injectable({ providedIn: 'root' })
export class ConversationApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/conversations`;
  private readonly starredUrl = `${environment.apiUrl}/starred-messages`;

  list(filters?: { activeFrom?: string | null; activeTo?: string | null }): Observable<Conversation[]> {
    let params = new HttpParams();
    if (filters?.activeFrom) {
      params = params.set('activeFrom', filters.activeFrom);
    }
    if (filters?.activeTo) {
      params = params.set('activeTo', filters.activeTo);
    }
    return this.http.get<Conversation[]>(this.baseUrl, { params });
  }

  openOrGetDirect(otherUserId: number): Observable<Conversation> {
    return this.http.post<Conversation>(`${this.baseUrl}/direct/${otherUserId}`, {});
  }

  getById(conversationId: number): Observable<Conversation> {
    return this.http.get<Conversation>(`${this.baseUrl}/${conversationId}`);
  }

  listMessages(conversationId: number, query?: string): Observable<ChatMessage[]> {
    let params = new HttpParams();
    const q = query?.trim();
    if (q) {
      params = params.set('q', q);
    }
    return this.http.get<ChatMessage[]>(`${this.baseUrl}/${conversationId}/messages`, { params });
  }

  sendMessage(
    conversationId: number,
    content: string,
    replyToMessageId?: number | null
  ): Observable<ChatMessage> {
    return this.http.post<ChatMessage>(`${this.baseUrl}/${conversationId}/messages`, {
      content,
      replyToMessageId: replyToMessageId ?? null
    });
  }

  sendVoiceMessage(
    conversationId: number,
    file: Blob,
    durationMs: number,
    filename = 'voice.webm'
  ): Observable<ChatMessage> {
    const formData = new FormData();
    formData.append('file', file, filename);
    formData.append('durationMs', String(Math.round(durationMs)));
    return this.http.post<ChatMessage>(`${this.baseUrl}/${conversationId}/messages/voice`, formData);
  }

  forwardMessage(
    conversationId: number,
    messageId: number,
    targetConversationId: number
  ): Observable<ChatMessage> {
    return this.http.post<ChatMessage>(
      `${this.baseUrl}/${conversationId}/messages/${messageId}/forward`,
      { targetConversationId }
    );
  }

  reactToMessage(conversationId: number, messageId: number, emoji: string): Observable<ChatMessage> {
    return this.http.put<ChatMessage>(
      `${this.baseUrl}/${conversationId}/messages/${messageId}/reactions`,
      { emoji }
    );
  }

  removeReaction(conversationId: number, messageId: number): Observable<ChatMessage> {
    return this.http.delete<ChatMessage>(
      `${this.baseUrl}/${conversationId}/messages/${messageId}/reactions`
    );
  }

  starMessage(conversationId: number, messageId: number): Observable<ChatMessage> {
    return this.http.put<ChatMessage>(
      `${this.baseUrl}/${conversationId}/messages/${messageId}/star`,
      {}
    );
  }

  unstarMessage(conversationId: number, messageId: number): Observable<ChatMessage> {
    return this.http.delete<ChatMessage>(
      `${this.baseUrl}/${conversationId}/messages/${messageId}/star`
    );
  }

  listStarredMessages(): Observable<StarredMessageItem[]> {
    return this.http.get<StarredMessageItem[]>(this.starredUrl);
  }
}
