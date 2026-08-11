import { http } from './http'
import type { ApiResponse, ChatMessage, ChatUser, Conversation, PageResult } from '@/types/api'

export async function fetchConversations(): Promise<Conversation[]> {
  const response = await http.get<ApiResponse<Conversation[]>>('/messages/conversations')
  return response.data.data
}

export async function fetchChatHistory(userId: string, page = 1, size = 50): Promise<PageResult<ChatMessage>> {
  const response = await http.get<ApiResponse<PageResult<ChatMessage>>>(`/messages/conversation/${userId}`, {
    params: { page, size },
  })
  return response.data.data
}

export async function fetchChatContact(userId: string): Promise<ChatUser> {
  const response = await http.get<ApiResponse<ChatUser>>(`/messages/contacts/${userId}`)
  return response.data.data
}
