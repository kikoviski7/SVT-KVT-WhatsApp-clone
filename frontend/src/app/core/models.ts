export interface UserSummary {
  id: number;
  username: string;
  firstName: string;
  lastName: string;
  phone: string;
  email: string;
  profileImagePath: string | null;
  about: string | null;
  lastActivityAt: string | null;
}

export interface Conversation {
  id: number;
  type: 'DIRECT' | 'GROUP';
  lastMessageAt: string | null;
  otherParticipant: UserSummary | null;
  unreadCount: number;
}
