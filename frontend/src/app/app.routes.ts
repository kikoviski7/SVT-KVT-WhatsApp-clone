import { Routes } from '@angular/router';
import { ChatListComponent } from './features/chat-list/chat-list.component';
import { UserSearchComponent } from './features/user-search/user-search.component';
import { ConversationComponent } from './features/conversation/conversation.component';

export const routes: Routes = [
  { path: '', component: ChatListComponent },
  { path: 'search', component: UserSearchComponent },
  { path: 'conversations/:id', component: ConversationComponent },
  { path: '**', redirectTo: '' }
];
