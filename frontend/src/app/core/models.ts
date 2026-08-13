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
  role: 'USER' | 'SYSTEM_ADMIN';
}

export interface PendingRegistration {
  id: number;
  username: string;
  firstName: string;
  lastName: string;
  phone: string;
  email: string;
  registrationStatus: 'PENDING' | 'APPROVED' | 'REJECTED';
  createdAt: string;
}

export interface AdminUser {
  id: number;
  username: string;
  firstName: string;
  lastName: string;
  phone: string;
  email: string;
  role: 'USER' | 'SYSTEM_ADMIN';
  registrationStatus: 'PENDING' | 'APPROVED' | 'REJECTED';
  blocked: boolean;
  permanentBlock: boolean;
  blockReason: string | null;
  blockedAt: string | null;
  blockUntil: string | null;
  lastActivityAt: string | null;
}

export interface NamedCount {
  id: number;
  name: string;
  count: number;
}

export interface PeriodCount {
  period: string;
  count: number;
}

export interface AnalyticsOverview {
  from: string;
  to: string;
  granularity: 'DAY' | 'WEEK' | 'MONTH' | 'YEAR';
  registeredUsers: number;
  activeUsers: number;
  textMessages: number;
  voiceMessages: number;
  totalMessages: number;
  groupsCreated: number;
  topUsers: NamedCount[];
  topGroups: NamedCount[];
  messageSeries: PeriodCount[];
  activeUserSeries: PeriodCount[];
}

export interface Conversation {
  id: number;
  type: 'DIRECT' | 'GROUP';
  lastMessageAt: string | null;
  otherParticipant: UserSummary | null;
  unreadCount: number;
  lastMessagePreview: string | null;
}

export interface ReactionCount {
  emoji: string;
  count: number;
  reactedByMe: boolean;
}

export interface ChatMessage {
  id: number;
  conversationId: number;
  senderId: number | null;
  senderUsername: string | null;
  senderFirstName: string | null;
  senderLastName: string | null;
  type: 'TEXT' | 'VOICE' | 'SYSTEM';
  content: string | null;
  sentAt: string;
  deliveryStatus: 'SENT' | 'DELIVERED' | 'READ' | null;
  replyToMessageId: number | null;
  replyToContent: string | null;
  replyToSenderName: string | null;
  forwarded: boolean;
  forwardedFromMessageId: number | null;
  reactions: ReactionCount[];
  starred: boolean;
}

export interface StarredMessageItem {
  id: number;
  starredAt: string;
  message: ChatMessage;
}
