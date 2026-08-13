import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AnalyticsOverview } from '../../core/models';
import { AdminApiService } from '../../core/admin-api.service';

@Component({
  selector: 'app-admin-analytics',
  imports: [RouterLink, FormsModule],
  templateUrl: './admin-analytics.component.html',
  styleUrl: './admin-analytics.component.scss'
})
export class AdminAnalyticsComponent implements OnInit {
  private readonly adminApi = inject(AdminApiService);

  readonly data = signal<AnalyticsOverview | null>(null);
  readonly error = signal<string | null>(null);
  readonly loading = signal(false);

  from = '';
  to = '';
  granularity: 'DAY' | 'WEEK' | 'MONTH' | 'YEAR' = 'DAY';

  ngOnInit(): void {
    const now = new Date();
    const monthAgo = new Date(now);
    monthAgo.setDate(now.getDate() - 30);
    this.to = now.toISOString().slice(0, 10);
    this.from = monthAgo.toISOString().slice(0, 10);
    this.load();
  }

  load(): void {
    if (!this.from || !this.to) {
      this.error.set('Select from and to dates.');
      return;
    }
    this.loading.set(true);
    this.error.set(null);
    this.adminApi
      .analytics(`${this.from}T00:00:00Z`, `${this.to}T23:59:59Z`, this.granularity)
      .subscribe({
        next: (overview) => {
          this.data.set(overview);
          this.loading.set(false);
        },
        error: (err) => {
          this.loading.set(false);
          this.error.set(err?.error?.detail || err?.error?.message || 'Could not load analytics.');
        }
      });
  }
}
