import { Routes } from '@angular/router';
import { UserSearchComponent } from './features/user-search/user-search.component';
import { ConversationComponent } from './features/conversation/conversation.component';

export const routes: Routes = [
  { path: '', component: UserSearchComponent },
  { path: 'conversations/:id', component: ConversationComponent },
  { path: '**', redirectTo: '' }
];
