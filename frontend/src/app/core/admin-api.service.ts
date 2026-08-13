import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { PendingRegistration } from './models';

@Injectable({ providedIn: 'root' })
export class AdminApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/admin/registrations`;

  listPending(): Observable<PendingRegistration[]> {
    return this.http.get<PendingRegistration[]>(`${this.baseUrl}/pending`);
  }

  approve(userId: number): Observable<PendingRegistration> {
    return this.http.post<PendingRegistration>(`${this.baseUrl}/${userId}/approve`, {});
  }

  reject(userId: number): Observable<PendingRegistration> {
    return this.http.post<PendingRegistration>(`${this.baseUrl}/${userId}/reject`, {});
  }
}
