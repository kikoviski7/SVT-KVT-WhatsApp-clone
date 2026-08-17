import {
  AfterViewInit,
  ChangeDetectorRef,
  Component,
  ElementRef,
  OnDestroy,
  OnInit,
  ViewChild,
  inject,
  signal
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import {
  Chart,
  BarController,
  BarElement,
  CategoryScale,
  DoughnutController,
  ArcElement,
  Legend,
  LinearScale,
  LineController,
  LineElement,
  PointElement,
  Tooltip,
  Filler
} from 'chart.js';
import { AnalyticsOverview } from '../../core/models';
import { AdminApiService } from '../../core/admin-api.service';

Chart.register(
  BarController,
  BarElement,
  CategoryScale,
  LinearScale,
  LineController,
  LineElement,
  PointElement,
  DoughnutController,
  ArcElement,
  Tooltip,
  Legend,
  Filler
);

@Component({
  selector: 'app-admin-analytics',
  imports: [RouterLink, FormsModule],
  templateUrl: './admin-analytics.component.html',
  styleUrl: './admin-analytics.component.scss'
})
export class AdminAnalyticsComponent implements OnInit, AfterViewInit, OnDestroy {
  @ViewChild('messagesChart') private messagesChartRef?: ElementRef<HTMLCanvasElement>;
  @ViewChild('activeUsersChart') private activeUsersChartRef?: ElementRef<HTMLCanvasElement>;
  @ViewChild('topUsersChart') private topUsersChartRef?: ElementRef<HTMLCanvasElement>;
  @ViewChild('topGroupsChart') private topGroupsChartRef?: ElementRef<HTMLCanvasElement>;
  @ViewChild('messageTypeChart') private messageTypeChartRef?: ElementRef<HTMLCanvasElement>;

  private readonly adminApi = inject(AdminApiService);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly charts: Chart[] = [];
  private viewReady = false;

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

  ngAfterViewInit(): void {
    this.viewReady = true;
    this.renderCharts();
  }

  ngOnDestroy(): void {
    this.destroyCharts();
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
          this.cdr.detectChanges();
          setTimeout(() => this.renderCharts(), 0);
        },
        error: (err) => {
          this.loading.set(false);
          this.error.set(err?.error?.detail || err?.error?.message || 'Could not load analytics.');
        }
      });
  }

  private renderCharts(): void {
    if (!this.viewReady) {
      return;
    }
    const overview = this.data();
    if (!overview) {
      return;
    }
    this.destroyCharts();

    if (this.messagesChartRef) {
      this.charts.push(
        new Chart(this.messagesChartRef.nativeElement, {
          type: 'line',
          data: {
            labels: overview.messageSeries.map((item) => item.period),
            datasets: [
              {
                label: 'Messages',
                data: overview.messageSeries.map((item) => item.count),
                borderColor: '#128c7e',
                backgroundColor: 'rgba(18, 140, 126, 0.15)',
                fill: true,
                tension: 0.25
              }
            ]
          },
          options: this.lineOptions('Messages by period')
        })
      );
    }

    if (this.activeUsersChartRef) {
      this.charts.push(
        new Chart(this.activeUsersChartRef.nativeElement, {
          type: 'line',
          data: {
            labels: overview.activeUserSeries.map((item) => item.period),
            datasets: [
              {
                label: 'Active users',
                data: overview.activeUserSeries.map((item) => item.count),
                borderColor: '#075e54',
                backgroundColor: 'rgba(7, 94, 84, 0.15)',
                fill: true,
                tension: 0.25
              }
            ]
          },
          options: this.lineOptions('Active users by period')
        })
      );
    }

    if (this.topUsersChartRef) {
      this.charts.push(
        new Chart(this.topUsersChartRef.nativeElement, {
          type: 'bar',
          data: {
            labels: overview.topUsers.map((item) => item.name),
            datasets: [
              {
                label: 'Messages',
                data: overview.topUsers.map((item) => item.count),
                backgroundColor: '#25d366'
              }
            ]
          },
          options: this.barOptions('Top users')
        })
      );
    }

    if (this.topGroupsChartRef) {
      this.charts.push(
        new Chart(this.topGroupsChartRef.nativeElement, {
          type: 'bar',
          data: {
            labels: overview.topGroups.map((item) => item.name),
            datasets: [
              {
                label: 'Messages',
                data: overview.topGroups.map((item) => item.count),
                backgroundColor: '#34b7f1'
              }
            ]
          },
          options: this.barOptions('Top groups')
        })
      );
    }

    if (this.messageTypeChartRef) {
      this.charts.push(
        new Chart(this.messageTypeChartRef.nativeElement, {
          type: 'doughnut',
          data: {
            labels: ['Text', 'Voice'],
            datasets: [
              {
                data: [overview.textMessages, overview.voiceMessages],
                backgroundColor: ['#128c7e', '#34b7f1']
              }
            ]
          },
          options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
              legend: { position: 'bottom' },
              title: { display: false }
            }
          }
        })
      );
    }
  }

  private lineOptions(title: string) {
    return {
      responsive: true,
      maintainAspectRatio: false,
      plugins: {
        legend: { display: false },
        title: { display: false, text: title }
      },
      scales: {
        y: { beginAtZero: true, ticks: { precision: 0 } }
      }
    };
  }

  private barOptions(title: string) {
    return {
      indexAxis: 'y' as const,
      responsive: true,
      maintainAspectRatio: false,
      plugins: {
        legend: { display: false },
        title: { display: false, text: title }
      },
      scales: {
        x: { beginAtZero: true, ticks: { precision: 0 } }
      }
    };
  }

  private destroyCharts(): void {
    while (this.charts.length) {
      this.charts.pop()?.destroy();
    }
  }
}
