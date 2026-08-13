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

export interface Conversation {
  id: number;
  type: 'DIRECT' | 'GROUP';
  lastMessageAt: string | null;
  otherParticipant: UserSummary | null;
  unreadCount: number;
  lastMessagePreview: string | null;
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
}
