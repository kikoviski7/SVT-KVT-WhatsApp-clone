import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { GroupDetails, InviteLink, UserSummary } from '../../core/models';
import { GroupApiService } from '../../core/group-api.service';
import { UserApiService } from '../../core/user-api.service';

@Component({
  selector: 'app-group-settings',
  imports: [FormsModule, RouterLink],
  templateUrl: './group-settings.component.html',
  styleUrl: './group-settings.component.scss'
})
export class GroupSettingsComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly groupApi = inject(GroupApiService);
  private readonly userApi = inject(UserApiService);

  readonly details = signal<GroupDetails | null>(null);
  readonly users = signal<UserSummary[]>([]);
  readonly invite = signal<InviteLink | null>(null);
  readonly error = signal<string | null>(null);
  readonly info = signal<string | null>(null);

  groupId = 0;
  name = '';
  description = '';
  addUserId: number | null = null;
  selectedFile: File | null = null;

  ngOnInit(): void {
    this.groupId = Number(this.route.snapshot.paramMap.get('groupId'));
    this.reload();
    this.userApi.list().subscribe({
      next: (users) => this.users.set(users)
    });
  }

  save(): void {
    this.groupApi.update(this.groupId, { name: this.name, description: this.description }, this.selectedFile).subscribe({
      next: () => {
        this.info.set('Group updated.');
        this.selectedFile = null;
        this.reload();
      },
      error: (err) => this.error.set(err?.error?.detail || err?.error?.message || 'Update failed.')
    });
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.selectedFile = input.files?.[0] ?? null;
  }

  addMember(): void {
    if (this.addUserId == null) {
      return;
    }
    this.groupApi.addMember(this.groupId, this.addUserId).subscribe({
      next: (details) => {
        this.details.set(details);
        this.addUserId = null;
        this.info.set('Member added.');
      },
      error: (err) => this.error.set(err?.error?.detail || err?.error?.message || 'Could not add member.')
    });
  }

  removeMember(userId: number): void {
    this.groupApi.removeMember(this.groupId, userId).subscribe({
      next: (details) => this.details.set(details),
      error: (err) => this.error.set(err?.error?.detail || err?.error?.message || 'Could not remove member.')
    });
  }

  makeAdmin(userId: number): void {
    this.groupApi.updateMemberRole(this.groupId, userId, 'ADMIN').subscribe({
      next: (details) => this.details.set(details),
      error: (err) => this.error.set(err?.error?.detail || err?.error?.message || 'Could not update role.')
    });
  }

  makeMember(userId: number): void {
    this.groupApi.updateMemberRole(this.groupId, userId, 'MEMBER').subscribe({
      next: (details) => this.details.set(details),
      error: (err) => this.error.set(err?.error?.detail || err?.error?.message || 'Could not update role.')
    });
  }

  generateInvite(): void {
    this.groupApi.generateInvite(this.groupId).subscribe({
      next: (invite) => {
        this.invite.set(invite);
        this.reload();
      },
      error: (err) => this.error.set(err?.error?.detail || err?.error?.message || 'Could not create invite.')
    });
  }

  revokeInvite(): void {
    this.groupApi.revokeInvite(this.groupId).subscribe({
      next: (invite) => {
        this.invite.set(invite);
        this.reload();
      },
      error: (err) => this.error.set(err?.error?.detail || err?.error?.message || 'Could not revoke invite.')
    });
  }

  openChat(): void {
    const conversationId = this.details()?.conversation.id;
    if (conversationId) {
      void this.router.navigate(['/conversations', conversationId]);
    }
  }

  availableUsers(): UserSummary[] {
    const memberIds = new Set((this.details()?.members ?? []).map((m) => m.userId));
    return this.users().filter((u) => !memberIds.has(u.id));
  }

  private reload(): void {
    this.groupApi.get(this.groupId).subscribe({
      next: (details) => {
        this.details.set(details);
        this.name = details.conversation.groupName || '';
        this.description = details.conversation.groupDescription || '';
        this.invite.set({
          token: details.conversation.inviteToken,
          active: details.conversation.inviteActive,
          joinPath: details.conversation.inviteToken ? `/join/${details.conversation.inviteToken}` : null
        });
      },
      error: (err) => this.error.set(err?.error?.detail || err?.error?.message || 'Could not load group.')
    });
  }
}
