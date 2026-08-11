import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Conversation } from './models';

@Injectable({ providedIn: 'root' })
export class ConversationApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/conversations`;

  openOrGetDirect(otherUserId: number): Observable<Conversation> {
    return this.http.post<Conversation>(`${this.baseUrl}/direct/${otherUserId}`, {});
  }

  getById(conversationId: number): Observable<Conversation> {
    return this.http.get<Conversation>(`${this.baseUrl}/${conversationId}`);
  }
}
