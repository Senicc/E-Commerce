export type MessageType = 'TEXT' | 'IMAGE' | 'FILE' | 'SYSTEM';

export interface SenderInfo {
  id        : string;
  firstName : string;
  lastName  : string;
  avatarUrl : string | null;
  role      : 'ADMIN' | 'CAISSIER' | 'CLIENT';
}

export interface Message {
  id             : string;
  conversationId : string;
  sender         : SenderInfo;
  content        : string | null;
  messageType    : MessageType;
  fileUrl        : string | null;
  fileName       : string | null;
  isRead         : boolean;
  readAt         : string | null;
  createdAt      : string;
}

export type ConversationStatus = 'OPEN' | 'PENDING' | 'RESOLVED' | 'CLOSED';

export interface ParticipantInfo {
  id        : string;
  firstName : string;
  lastName  : string;
  avatarUrl : string | null;
}

export interface ConversationSummary {
  id             : string;
  customer       : ParticipantInfo;
  agent          : ParticipantInfo | null;
  status         : ConversationStatus;
  subject        : string | null;
  unreadCount    : number;
  lastMessageAt  : string | null;
  createdAt      : string;
}
