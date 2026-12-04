<template>
  <div class="anti-fraud-container">
    <div class="header">
      <div class="back-button" @click="goBack">返回</div>
      <h1 class="title">反诈 AI 知识顾问</h1>
      <div class="chat-id">会话ID: {{ chatId }}</div>
    </div>

    <div class="mode-tabs">
      <button :class="{ active: mode === 'chat' }" @click="mode = 'chat'">智能对话</button>
      <button :class="{ active: mode === 'rag' }" @click="mode = 'rag'">知识库问答</button>
    </div>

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
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { useHead } from '@vueuse/head'
import ChatRoom from '../components/ChatRoom.vue'
import AppFooter from '../components/AppFooter.vue'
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

const router = useRouter()
const messages = ref([])
const chatId = ref('')
const mode = ref('chat')
const connectionStatus = ref('disconnected')
let eventSource = null

const generateChatId = () => 'anti_fraud_' + Math.random().toString(36).substring(2, 10)

const addMessage = (content, isUser) => {
  messages.value.push({ content, isUser, time: Date.now() })
}

const sendMessage = (message) => {
  addMessage(message, true)

  if (eventSource) {
    eventSource.close()
  }

  const aiMessageIndex = messages.value.length
  addMessage('', false)

  connectionStatus.value = 'connecting'
  const connectFn = mode.value === 'rag' ? chatWithAntiFraudRag : chatWithAntiFraudConsultant
  eventSource = connectFn(message, chatId.value)

  eventSource.onmessage = (event) => {
    const data = event.data
    if (data && data !== '[DONE]') {
      if (aiMessageIndex < messages.value.length) {
        messages.value[aiMessageIndex].content += data
      }
    }
    if (data === '[DONE]') {
      connectionStatus.value = 'disconnected'
      eventSource.close()
    }
  }

  eventSource.onerror = () => {
    connectionStatus.value = 'error'
    eventSource.close()
  }
}

const goBack = () => router.push('/')

onMounted(() => {
  chatId.value = generateChatId()
  addMessage(
    '您好，我是反诈 AI 知识顾问。可帮您识别刷单、杀猪盘、冒充公检法等诈骗，也可基于反诈知识库回答问题。请描述您遇到的情况。',
    false
  )
})

onBeforeUnmount(() => {
  if (eventSource) eventSource.close()
})
</script>

<style scoped>
.anti-fraud-container {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  background-color: #f0f4f8;
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 24px;
  background: linear-gradient(135deg, #1a5276, #2471a3);
  color: white;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
  position: sticky;
  top: 0;
  z-index: 10;
}

.back-button {
  font-size: 16px;
  cursor: pointer;
  display: flex;
  align-items: center;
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

.chat-id {
  font-size: 14px;
  opacity: 0.85;
}

.mode-tabs {
  display: flex;
  justify-content: center;
  gap: 12px;
  padding: 12px;
  background: #fff;
  border-bottom: 1px solid #e0e0e0;
}

.mode-tabs button {
  padding: 8px 24px;
  border: 1px solid #2471a3;
  border-radius: 20px;
  background: #fff;
  color: #2471a3;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.2s;
}

.mode-tabs button.active {
  background: #2471a3;
  color: #fff;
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

@media (max-width: 480px) {
  .chat-id { display: none; }
  .title { font-size: 16px; }
}
</style>
