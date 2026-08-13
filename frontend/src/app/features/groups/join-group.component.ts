import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { GroupApiService } from '../../core/group-api.service';

@Component({
  selector: 'app-join-group',
  imports: [RouterLink],
  templateUrl: './join-group.component.html',
  styleUrl: './join-group.component.scss'
})
export class JoinGroupComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly groupApi = inject(GroupApiService);

  readonly error = signal<string | null>(null);
  readonly loading = signal(true);

  ngOnInit(): void {
    const token = this.route.snapshot.paramMap.get('token');
    if (!token) {
      this.loading.set(false);
      this.error.set('Invalid invite link.');
      return;
    }
    this.groupApi.join(token).subscribe({
      next: (conversation) => {
        this.loading.set(false);
        void this.router.navigate(['/conversations', conversation.id]);
      },
      error: (err) => {
        this.loading.set(false);
        this.error.set(err?.error?.detail || err?.error?.message || 'Could not join group.');
      }
    });
  }
}
