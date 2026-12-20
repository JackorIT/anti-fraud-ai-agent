<template>
  <div class="chat-page">
    <ConversationSidebar
      :conversations="conversations"
      :active-id="currentId"
      :open="sidebarOpen"
      @create="startNewConversation"
      @select="openHistoryConversation"
      @remove="removeHistoryConversation"
      @close="sidebarOpen = false"
    />

    <div class="chat-main">
      <div class="header">
        <div class="header-left">
          <button class="sidebar-toggle" title="历史会话" @click="sidebarOpen = true">☰</button>
          <div class="back-button" @click="goBack">返回</div>
        </div>
        <h1 class="title">反诈 AI 知识顾问</h1>
        <div class="header-actions">
          <ThemeToggle />
          <UserMenu />
        </div>
      </div>

      <div class="mode-tabs">
        <button :class="{ active: mode === 'chat' }" @click="mode = 'chat'">智能对话</button>
        <button :class="{ active: mode === 'rag' }" @click="mode = 'rag'">知识库问答</button>
      </div>

      <div v-if="errorText" class="error-banner">{{ errorText }}</div>

      <div class="content-wrapper">
        <div class="chat-area">
          <ChatRoom
            :messages="messages"
            :connection-status="connectionStatus"
            ai-type="anti-fraud"
            @send-message="sendMessage"
          />
        </div>
      </div>

      <div class="footer-container">
        <AppFooter />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { useHead } from '@vueuse/head'
import ChatRoom from '../components/ChatRoom.vue'
import AppFooter from '../components/AppFooter.vue'
import UserMenu from '../components/UserMenu.vue'
import ThemeToggle from '../components/ThemeToggle.vue'
import ConversationSidebar from '../components/ConversationSidebar.vue'
import { useConversations } from '../composables/useConversations'
import { chatWithAntiFraudConsultant, chatWithAntiFraudRag } from '../api'

useHead({
  title: '反诈 AI 知识顾问 - 反诈 AI 超级智能体平台',
  meta: [
    {
      name: 'description',
      content: '反诈 AI 知识顾问基于 RAG 知识库，提供电信网络诈骗识别、防骗建议与应急处置指导'
    },
    {
      name: 'keywords',
      content: '反诈,电信网络诈骗,防骗指南,AI知识顾问,RAG,96110'
    }
  ]
})

const WELCOME_MESSAGE = '您好，我是反诈 AI 知识顾问。可帮您识别刷单、杀猪盘、冒充公检法等诈骗，也可基于反诈知识库回答问题。请描述您遇到的情况。'

const router = useRouter()
const messages = ref([])
const connectionStatus = ref('disconnected')
const errorText = ref('')
let activeStream = null

const {
  conversations,
  currentId,
  mode,
  sidebarOpen,
  loadConversations,
  startNew,
  openConversation,
  removeConversation,
  ensureChatId
} = useConversations('consultant')

const showWelcome = () => {
  messages.value = [{ content: WELCOME_MESSAGE, isUser: false, time: Date.now() }]
}

const stopStream = () => {
  if (activeStream) {
    activeStream.close()
    activeStream = null
  }
}

const startNewConversation = () => {
  stopStream()
  connectionStatus.value = 'disconnected'
  errorText.value = ''
  startNew()
  showWelcome()
}

const openHistoryConversation = async (conversationId) => {
  stopStream()
  connectionStatus.value = 'disconnected'
  try {
    messages.value = await openConversation(conversationId)
    errorText.value = ''
  } catch (error) {
    errorText.value = error.message
  }
}

const removeHistoryConversation = async (conversationId) => {
  if (!window.confirm('确定删除这条会话吗？删除后不可恢复。')) return
  try {
    const wasCurrent = await removeConversation(conversationId)
    if (wasCurrent) {
      startNewConversation()
    }
  } catch (error) {
    errorText.value = error.message
  }
}

const sendMessage = (message) => {
  stopStream()

  messages.value.push({ content: message, isUser: true, type: 'user-question', time: Date.now() })
  const aiMessageIndex = messages.value.length
  messages.value.push({ content: '', isUser: false, type: 'ai-answer', time: Date.now() })

  connectionStatus.value = 'connecting'
  errorText.value = ''

  const connectFn = mode.value === 'rag' ? chatWithAntiFraudRag : chatWithAntiFraudConsultant
  const stream = connectFn(message, ensureChatId(), (data) => {
    if (data === '[DONE]') return
    if (aiMessageIndex < messages.value.length) {
      messages.value[aiMessageIndex].content += data
    }
  })
  activeStream = stream

  stream.result
    .then(() => {
      if (activeStream !== stream) return
      connectionStatus.value = 'disconnected'
      activeStream = null
      // 刷新会话列表，让新会话和标题显示在侧边栏
      loadConversations()
    })
    .catch((error) => {
      // 主动关闭（切换会话、离开页面）时不提示错误
      if (activeStream !== stream || stream.closed) return
      connectionStatus.value = 'error'
      activeStream = null
      errorText.value = error.message || '连接失败，请稍后重试'
      if (messages.value[aiMessageIndex] && !messages.value[aiMessageIndex].content) {
        messages.value.splice(aiMessageIndex, 1)
      }
      loadConversations()
    })
}

const goBack = () => router.push('/')

onMounted(() => {
  showWelcome()
  loadConversations()
})

onBeforeUnmount(stopStream)
</script>

<style scoped>
.chat-page {
  display: flex;
  align-items: flex-start;
  min-height: 100vh;
  background-color: var(--bg-page);
}

.chat-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  min-height: 100vh;
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  padding: 16px 24px;
  background: linear-gradient(135deg, #1a5276, #2471a3);
  color: white;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
  position: sticky;
  top: 0;
  z-index: 10;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.sidebar-toggle {
  display: none;
  background: transparent;
  border: none;
  color: #fff;
  font-size: 20px;
  padding: 0 4px;
}

.back-button {
  font-size: 16px;
  cursor: pointer;
  display: flex;
  align-items: center;
  white-space: nowrap;
}

.back-button:before {
  content: '←';
  margin-right: 8px;
}

.title {
  font-size: 20px;
  font-weight: bold;
  margin: 0;
}

.mode-tabs {
  display: flex;
  justify-content: center;
  gap: 12px;
  padding: 12px;
  background: var(--bg-surface);
  border-bottom: 1px solid var(--border-color);
}

.mode-tabs button {
  padding: 8px 24px;
  border: 1px solid var(--brand-secondary);
  border-radius: 20px;
  background: var(--bg-surface);
  color: var(--brand-secondary);
  cursor: pointer;
  font-size: 14px;
  transition: all 0.2s;
}

.mode-tabs button.active {
  background: #2471a3;
  color: #fff;
}

.error-banner {
  margin: 12px 16px 0;
  padding: 10px 14px;
  border-radius: 8px;
  background: #fdf2f1;
  border: 1px solid #f5d5d2;
  color: #d4443c;
  font-size: 14px;
}

.content-wrapper {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.chat-area {
  flex: 1;
  padding: 16px;
  min-height: calc(100vh - 130px - 180px);
}

.footer-container {
  margin-top: auto;
}

@media (max-width: 768px) {
  .sidebar-toggle {
    display: block;
  }

  .header {
    padding: 12px 16px;
  }

  .title {
    font-size: 16px;
  }
}
</style>
