import { Routes } from '@angular/router';
import { authGuard, guestGuard, adminGuard } from './core/auth.guard';
import { ChatListComponent } from './features/chat-list/chat-list.component';
import { UserSearchComponent } from './features/user-search/user-search.component';
import { ConversationComponent } from './features/conversation/conversation.component';
import { LoginComponent } from './features/auth/login.component';
import { RegisterComponent } from './features/auth/register.component';
import { AdminRegistrationsComponent } from './features/admin/admin-registrations.component';
import { AdminUsersComponent } from './features/admin/admin-users.component';
import { AdminAnalyticsComponent } from './features/admin/admin-analytics.component';
import { ProfileComponent } from './features/profile/profile.component';
import { StarredMessagesComponent } from './features/starred/starred-messages.component';

export const routes: Routes = [
  { path: 'login', component: LoginComponent, canActivate: [guestGuard] },
  { path: 'register', component: RegisterComponent, canActivate: [guestGuard] },
  { path: '', component: ChatListComponent, canActivate: [authGuard] },
  { path: 'profile', component: ProfileComponent, canActivate: [authGuard] },
  { path: 'starred', component: StarredMessagesComponent, canActivate: [authGuard] },
  { path: 'search', component: UserSearchComponent, canActivate: [authGuard] },
  { path: 'conversations/:id', component: ConversationComponent, canActivate: [authGuard] },
  { path: 'admin/registrations', component: AdminRegistrationsComponent, canActivate: [adminGuard] },
  { path: 'admin/users', component: AdminUsersComponent, canActivate: [adminGuard] },
  { path: 'admin/analytics', component: AdminAnalyticsComponent, canActivate: [adminGuard] },
  { path: '**', redirectTo: '' }
];
