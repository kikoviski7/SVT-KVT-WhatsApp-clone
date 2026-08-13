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

  updateProfile(fields: {
    firstName: string;
    lastName: string;
    phone: string;
    email: string;
  }, profileImage?: File | null): Observable<UserSummary> {
    const formData = new FormData();
    formData.append('firstName', fields.firstName);
    formData.append('lastName', fields.lastName);
    formData.append('phone', fields.phone);
    formData.append('email', fields.email);
    if (profileImage) {
      formData.append('profileImage', profileImage, profileImage.name);
    }
    return this.http.put<UserSummary>(`${this.baseUrl}/me`, formData);
  }

  changePassword(currentPassword: string, newPassword: string): Observable<void> {
    return this.http.put<void>(`${this.baseUrl}/me/password`, { currentPassword, newPassword });
  }
}
