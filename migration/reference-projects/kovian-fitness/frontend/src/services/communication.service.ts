import api from './api'

export type Conversation = {
  id: string
  otherUserId: string
  otherUserName: string
  lastMessageAt?: string | null
  lastMessage?: string | null
  conversationType?: string
  title?: string | null
  assignedUserId?: string | null
  active?: boolean
  unreadCount?: number
}

export type ChatMessage = {
  id: string
  conversationId: string
  senderId: string
  senderName: string
  content: string
  createdDate: string
  readAt?: string | null
  messageType?: string
  replyToMessageId?: string | null
  editedAt?: string | null
  attachmentUrl?: string | null
  attachmentName?: string | null
}

export const getConversations = () => api.get<Conversation[]>('/communications').then(r => r.data)
export const openConversation = (userId: string) => api.post<Conversation>(`/communications/conversations/${userId}`).then(r => r.data)
export const getMessages = (conversationId: string, page = 0, size = 50) =>
  api.get<ChatMessage[]>(`/communications/conversations/${conversationId}/messages`, { params: { page, size } }).then(r => r.data)
export const sendMessage = (conversationId: string, content: string, options?: { messageType?: string; replyToMessageId?: string; attachmentUrl?: string; attachmentName?: string }) =>
  api.post<ChatMessage>(`/communications/conversations/${conversationId}/messages`, { content, ...options }).then(r => r.data)
export const markConversationRead = (conversationId: string) =>
  api.post<{ message: string }>(`/communications/conversations/${conversationId}/read`).then(r => r.data)

export const openSupportConversation = (clientUserId: string) =>
  api.post<Conversation>(`/communications/support/${clientUserId}`).then(r => r.data)
export const createTeamConversation = (title: string, participantIds: string[]) =>
  api.post<Conversation>('/communications/team', participantIds, { params: { title } }).then(r => r.data)
export const searchConversationMessages = (conversationId: string, query: string, page = 0, size = 50) =>
  api.get<ChatMessage[]>(`/communications/conversations/${conversationId}/messages/search`, { params: { q: query, page, size } }).then(r => r.data)
export const editMessage = (conversationId: string, messageId: string, content: string) =>
  api.patch<ChatMessage>(`/communications/conversations/${conversationId}/messages/${messageId}`, { content }).then(r => r.data)
export const setConversationStatus = (conversationId: string, active: boolean) =>
  api.patch<{ message: string }>(`/communications/conversations/${conversationId}/status`, null, { params: { active } }).then(r => r.data)
export const assignConversation = (conversationId: string, assigneeUserId: string) =>
  api.patch<{ message: string }>(`/communications/conversations/${conversationId}/assignment`, null, { params: { assigneeUserId } }).then(r => r.data)

export const searchMessages = searchConversationMessages
