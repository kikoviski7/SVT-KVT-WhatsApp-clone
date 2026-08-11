import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { UserSummary } from './models';

@Injectable({ providedIn: 'root' })
export class UserApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/users`;

  search(query: string): Observable<UserSummary[]> {
    const params = new HttpParams().set('q', query);
    return this.http.get<UserSummary[]>(`${this.baseUrl}/search`, { params });
  }

  list(): Observable<UserSummary[]> {
    return this.http.get<UserSummary[]>(this.baseUrl);
  }

  me(): Observable<UserSummary> {
    return this.http.get<UserSummary>(`${this.baseUrl}/me`);
  }
}
