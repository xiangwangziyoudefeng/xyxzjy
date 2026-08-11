<script setup lang="ts">
import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { Client } from '@stomp/stompjs'

import { fetchChatContact, fetchChatHistory, fetchConversations } from '@/api/chat'
import { useUserStore } from '@/stores/user'
import type { ChatMessage, ChatUser, Conversation } from '@/types/api'
import { getApiErrorMessage } from '@/utils/apiError'
import { createChatSocket } from '@/utils/chatSocket'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const conversations = ref<Conversation[]>([])
const contact = ref<ChatUser | null>(null)
const messages = ref<ChatMessage[]>([])
const content = ref('')
const loading = ref(false)
const connected = ref(false)
const messagePanel = ref<HTMLElement>()
let socket: Client | null = null

async function loadConversations() {
  try {
    conversations.value = await fetchConversations()
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '会话列表加载失败'))
  }
}

async function openConversation(userId?: string) {
  if (!userId) {
    contact.value = null
    messages.value = []
    return
  }
  loading.value = true
  try {
    const [user, history] = await Promise.all([
      fetchChatContact(userId),
      fetchChatHistory(userId),
    ])
    contact.value = user
    messages.value = history.records
    await scrollToBottom()
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '聊天记录加载失败'))
    await router.replace('/chat')
  } finally {
    loading.value = false
  }
}

function selectConversation(userId: string) {
  router.push(`/chat/${userId}`)
}

function sendMessage() {
  const text = content.value.trim()
  if (!text || !contact.value || !socket?.connected) {
    if (!socket?.connected) ElMessage.warning('聊天连接尚未建立')
    return
  }
  const optimisticMessage: ChatMessage = {
    id: `pending-${Date.now()}`,
    senderId: userStore.user?.id ?? '',
    receiverId: contact.value.id,
    content: text,
    createTime: new Date().toISOString(),
  }
  messages.value.push(optimisticMessage)
  const existingConversation = conversations.value.find((item) => item.counterpart.id === contact.value?.id)
  if (existingConversation) {
    existingConversation.lastMessage = optimisticMessage
  } else {
    conversations.value.unshift({ counterpart: contact.value, lastMessage: optimisticMessage })
  }
  scrollToBottom()
  socket.publish({
    destination: '/app/chat.send',
    body: JSON.stringify({ receiverId: contact.value.id, content: text }),
  })
  content.value = ''
}

async function handleIncoming(message: ChatMessage) {
  const currentUserId = userStore.user?.id
  const contactId = contact.value?.id
  const belongsToCurrent = Boolean(currentUserId && contactId &&
    ((message.senderId === currentUserId && message.receiverId === contactId) ||
      (message.senderId === contactId && message.receiverId === currentUserId)))
  if (belongsToCurrent && !messages.value.some((item) => item.id === message.id)) {
    messages.value.push(message)
    await scrollToBottom()
  }
  await loadConversations()
}

async function scrollToBottom() {
  await nextTick()
  if (messagePanel.value) messagePanel.value.scrollTop = messagePanel.value.scrollHeight
}

watch(() => route.params.userId, (value) => openConversation(typeof value === 'string' ? value : undefined), {
  immediate: true,
})

onMounted(async () => {
  await loadConversations()
  if (!userStore.token) return
  socket = createChatSocket(userStore.token, {
    onConnected: () => { connected.value = true },
    onDisconnected: () => { connected.value = false },
    onMessage: handleIncoming,
    onError: async (message) => {
      ElMessage.error(message)
      if (contact.value) await openConversation(contact.value.id)
    },
  })
  socket.activate()
})

onBeforeUnmount(() => {
  socket?.deactivate()
})
</script>

<template>
  <section :class="['chat-shell', { 'has-conversation': contact }]" aria-label="即时聊天">
    <aside class="conversation-sidebar">
      <div class="conversation-heading">
        <div><p class="eyebrow">即时消息</p><h1>会话</h1></div>
        <span :class="['connection-dot', { connected }]" :title="connected ? '已连接' : '连接中'" />
      </div>
      <button
        v-for="item in conversations"
        :key="item.counterpart.id"
        :class="['conversation-item', { active: contact?.id === item.counterpart.id }]"
        type="button"
        @click="selectConversation(item.counterpart.id)"
      >
        <span class="chat-avatar">{{ item.counterpart.nickname.slice(0, 1) }}<i v-if="item.counterpart.online" /></span>
        <span><strong>{{ item.counterpart.nickname }}</strong><small>{{ item.lastMessage.content }}</small></span>
      </button>
      <ElEmpty v-if="conversations.length === 0" :image-size="70" description="暂无会话" />
    </aside>

    <div v-if="contact" v-loading="loading" class="chat-main">
      <header class="chat-header">
        <button class="mobile-chat-back" type="button" aria-label="返回会话列表" @click="router.push('/chat')">‹</button>
        <div class="chat-avatar">{{ contact.nickname.slice(0, 1) }}</div>
        <div><strong>{{ contact.nickname }}</strong><span>{{ contact.school }} · {{ contact.online ? '在线' : '离线' }}</span></div>
      </header>
      <div ref="messagePanel" class="message-panel">
        <div
          v-for="message in messages"
          :key="message.id"
          :class="['message-row', { mine: message.senderId === userStore.user?.id }]"
        >
          <div class="message-bubble">{{ message.content }}</div>
          <time>{{ new Date(message.createTime).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) }}</time>
        </div>
        <ElEmpty v-if="messages.length === 0" description="发送第一条消息吧" />
      </div>
      <form class="message-composer" @submit.prevent="sendMessage">
        <ElInput
          v-model="content"
          type="textarea"
          :rows="3"
          maxlength="1000"
          resize="none"
          placeholder="输入消息，Ctrl + Enter 发送"
          @keydown.ctrl.enter.prevent="sendMessage"
        />
        <ElButton type="primary" native-type="submit" :disabled="!connected || !content.trim()">发送</ElButton>
      </form>
    </div>
    <div v-else class="chat-placeholder"><ElEmpty description="选择一个会话开始聊天" /></div>
  </section>
</template>
