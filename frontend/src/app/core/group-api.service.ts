import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Conversation, GroupDetails, InviteLink } from './models';

@Injectable({ providedIn: 'root' })
export class GroupApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/groups`;

  create(fields: {
    name: string;
    description?: string;
    memberIds: number[];
  }, groupImage?: File | null): Observable<Conversation> {
    const formData = new FormData();
    formData.append('name', fields.name);
    if (fields.description) {
      formData.append('description', fields.description);
    }
    if (fields.memberIds.length) {
      formData.append('memberIds', fields.memberIds.join(','));
    }
    if (groupImage) {
      formData.append('groupImage', groupImage, groupImage.name);
    }
    return this.http.post<Conversation>(this.baseUrl, formData);
  }

  get(groupId: number): Observable<GroupDetails> {
    return this.http.get<GroupDetails>(`${this.baseUrl}/${groupId}`);
  }

  update(
    groupId: number,
    fields: { name?: string; description?: string },
    groupImage?: File | null
  ): Observable<Conversation> {
    const formData = new FormData();
    if (fields.name != null) {
      formData.append('name', fields.name);
    }
    if (fields.description != null) {
      formData.append('description', fields.description);
    }
    if (groupImage) {
      formData.append('groupImage', groupImage, groupImage.name);
    }
    return this.http.put<Conversation>(`${this.baseUrl}/${groupId}`, formData);
  }

  addMember(groupId: number, userId: number): Observable<GroupDetails> {
    return this.http.post<GroupDetails>(`${this.baseUrl}/${groupId}/members`, { userId });
  }

  removeMember(groupId: number, userId: number): Observable<GroupDetails> {
    return this.http.delete<GroupDetails>(`${this.baseUrl}/${groupId}/members/${userId}`);
  }

  updateMemberRole(groupId: number, userId: number, role: 'ADMIN' | 'MEMBER'): Observable<GroupDetails> {
    return this.http.put<GroupDetails>(`${this.baseUrl}/${groupId}/members/${userId}/role`, { role });
  }

  generateInvite(groupId: number): Observable<InviteLink> {
    return this.http.post<InviteLink>(`${this.baseUrl}/${groupId}/invite-link`, {});
  }

  revokeInvite(groupId: number): Observable<InviteLink> {
    return this.http.delete<InviteLink>(`${this.baseUrl}/${groupId}/invite-link`);
  }

  join(token: string): Observable<Conversation> {
    return this.http.post<Conversation>(`${this.baseUrl}/join/${token}`, {});
  }
}
