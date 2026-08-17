import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { UserSummary } from './models';

export interface UserSearchFilters {
  query?: string;
  hasProfileImage?: boolean | null;
  activeFrom?: string | null;
  activeTo?: string | null;
}

@Injectable({ providedIn: 'root' })
export class UserApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/users`;

  search(filters: UserSearchFilters): Observable<UserSummary[]> {
    let params = new HttpParams();
    const q = filters.query?.trim();
    if (q) {
      params = params.set('q', q);
    }
    if (filters.hasProfileImage === true || filters.hasProfileImage === false) {
      params = params.set('hasProfileImage', String(filters.hasProfileImage));
    }
    if (filters.activeFrom) {
      params = params.set('activeFrom', filters.activeFrom);
    }
    if (filters.activeTo) {
      params = params.set('activeTo', filters.activeTo);
    }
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
    about: string;
  }, profileImage?: File | null): Observable<UserSummary> {
    const formData = new FormData();
    formData.append('firstName', fields.firstName);
    formData.append('lastName', fields.lastName);
    formData.append('phone', fields.phone);
    formData.append('email', fields.email);
    formData.append('about', fields.about);
    if (profileImage) {
      formData.append('profileImage', profileImage, profileImage.name);
    }
    return this.http.put<UserSummary>(`${this.baseUrl}/me`, formData);
  }

  changePassword(currentPassword: string, newPassword: string): Observable<void> {
    return this.http.put<void>(`${this.baseUrl}/me/password`, { currentPassword, newPassword });
  }
}
