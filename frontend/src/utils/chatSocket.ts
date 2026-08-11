import { Client, type IMessage } from '@stomp/stompjs'

import type { ApiResponse, ChatMessage } from '@/types/api'

interface ChatSocketHandlers {
  onConnected: () => void
  onDisconnected: () => void
  onMessage: (message: ChatMessage) => void
  onError: (message: string) => void
}

export function createChatSocket(token: string, handlers: ChatSocketHandlers): Client {
  const websocketProtocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
  const client = new Client({
    brokerURL: `${websocketProtocol}//${window.location.host}/api/ws`,
    connectHeaders: { Authorization: `Bearer ${token}` },
    reconnectDelay: 3000,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,
    debug: () => undefined,
    onConnect: () => {
      handlers.onConnected()
      client.subscribe('/user/queue/messages', (frame: IMessage) => {
        handlers.onMessage(JSON.parse(frame.body) as ChatMessage)
      })
      client.subscribe('/user/queue/errors', (frame: IMessage) => {
        const error = JSON.parse(frame.body) as ApiResponse<unknown>
        handlers.onError(error.message)
      })
    },
    onDisconnect: handlers.onDisconnected,
    onWebSocketClose: handlers.onDisconnected,
    onStompError: (frame) => handlers.onError(frame.headers.message || '聊天连接发生错误'),
    onWebSocketError: () => handlers.onError('聊天连接失败，正在重试'),
  })
  return client
}

