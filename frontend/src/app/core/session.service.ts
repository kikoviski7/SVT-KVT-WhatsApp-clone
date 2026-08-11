import { Injectable, signal } from '@angular/core';

const STORAGE_KEY = 'sitapp.currentUserId';

@Injectable({ providedIn: 'root' })
export class SessionService {
  private readonly currentUserIdSignal = signal<number | null>(this.readStoredId());

  readonly currentUserId = this.currentUserIdSignal.asReadonly();

  setCurrentUserId(userId: number | null): void {
    this.currentUserIdSignal.set(userId);
    if (userId == null) {
      localStorage.removeItem(STORAGE_KEY);
    } else {
      localStorage.setItem(STORAGE_KEY, String(userId));
    }
  }

  private readStoredId(): number | null {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) {
      return null;
    }
    const parsed = Number(raw);
    return Number.isFinite(parsed) ? parsed : null;
  }
}
