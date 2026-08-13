import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { AdminUser, AnalyticsOverview, PendingRegistration } from './models';

@Injectable({ providedIn: 'root' })
export class AdminApiService {
  private readonly http = inject(HttpClient);
  private readonly registrationsUrl = `${environment.apiUrl}/admin/registrations`;
  private readonly usersUrl = `${environment.apiUrl}/admin/users`;
  private readonly analyticsUrl = `${environment.apiUrl}/admin/analytics`;

  listPending(): Observable<PendingRegistration[]> {
    return this.http.get<PendingRegistration[]>(`${this.registrationsUrl}/pending`);
  }

  approve(userId: number): Observable<PendingRegistration> {
    return this.http.post<PendingRegistration>(`${this.registrationsUrl}/${userId}/approve`, {});
  }

  reject(userId: number): Observable<PendingRegistration> {
    return this.http.post<PendingRegistration>(`${this.registrationsUrl}/${userId}/reject`, {});
  }

  listUsers(): Observable<AdminUser[]> {
    return this.http.get<AdminUser[]>(this.usersUrl);
  }

  blockUser(userId: number, reason: string, until: string | null): Observable<AdminUser> {
    return this.http.post<AdminUser>(`${this.usersUrl}/${userId}/block`, { reason, until });
  }

  unblockUser(userId: number): Observable<AdminUser> {
    return this.http.post<AdminUser>(`${this.usersUrl}/${userId}/unblock`, {});
  }

  analytics(
    from: string,
    to: string,
    granularity: 'DAY' | 'WEEK' | 'MONTH' | 'YEAR'
  ): Observable<AnalyticsOverview> {
    const params = new HttpParams()
      .set('from', from)
      .set('to', to)
      .set('granularity', granularity);
    return this.http.get<AnalyticsOverview>(this.analyticsUrl, { params });
  }
}
