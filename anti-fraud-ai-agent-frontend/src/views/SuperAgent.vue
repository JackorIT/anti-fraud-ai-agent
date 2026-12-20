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
        <h1 class="title">反诈 AI 超级智能体</h1>
        <div class="header-actions">
          <ThemeToggle />
          <UserMenu />
        </div>
      </div>

      <div v-if="errorText" class="error-banner">{{ errorText }}</div>

      <div class="content-wrapper">
        <div class="chat-area">
          <ChatRoom
            :messages="messages"
            :connection-status="connectionStatus"
            ai-type="super"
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
import { chatWithAntiFraudManus } from '../api'

useHead({
  title: '反诈 AI 超级智能体 - 反诈 AI 超级智能体平台',
  meta: [
    {
      name: 'description',
      content: '反诈 AI 超级智能体基于 ReAct 自主规划，支持联网搜索、工具调用，实时流式输出反诈分析与处置建议'
    },
    {
      name: 'keywords',
      content: '反诈AI,超级智能体,ReAct,Tool Calling,SSE,电信网络诈骗'
    }
  ]
})

const WELCOME_MESSAGE = '您好，我是反诈 AI 超级智能体。请描述您遇到的疑似诈骗情况，我将自主分析风险、检索案例并给出完整处置方案。'

const router = useRouter()
const messages = ref([])
const connectionStatus = ref('disconnected')
const errorText = ref('')
let activeStream = null

const {
  conversations,
  currentId,
  sidebarOpen,
  loadConversations,
  startNew,
  openConversation,
  removeConversation,
  ensureChatId
} = useConversations('super_agent')

// 添加消息到列表
const addMessage = (content, isUser, type = '') => {
  messages.value.push({
    content,
    isUser,
    type,
    time: new Date().getTime()
  })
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
  addMessage(WELCOME_MESSAGE, false)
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

// 发送消息
const sendMessage = (message) => {
  stopStream()
  addMessage(message, true, 'user-question')
  errorText.value = ''

  // 设置连接状态
  connectionStatus.value = 'connecting'

  // 临时存储
  let messageBuffer = [] // 用于存储SSE消息的缓冲区
  let lastBubbleTime = Date.now() // 上一个气泡的创建时间
  let isFirstResponse = true // 是否是第一次响应

  const chineseEndPunctuation = ['。', '！', '？', '…'] // 中文句子结束标点
  const minBubbleInterval = 800 // 气泡最小间隔时间(毫秒)

  // 创建消息气泡的函数
  const createBubble = (content, type = 'ai-answer') => {
    if (!content.trim()) return

    // 添加适当的延迟，使消息显示更自然
    const now = Date.now()
    const timeSinceLastBubble = now - lastBubbleTime

    if (isFirstResponse) {
      // 第一条消息立即显示
      addMessage(content, false, type)
      isFirstResponse = false
    } else if (timeSinceLastBubble < minBubbleInterval) {
      // 如果与上一气泡间隔太短，添加一个延迟
      setTimeout(() => {
        addMessage(content, false, type)
      }, minBubbleInterval - timeSinceLastBubble)
    } else {
      // 正常添加消息
      addMessage(content, false, type)
    }

    lastBubbleTime = now
    messageBuffer = [] // 清空缓冲区
  }

  const stream = chatWithAntiFraudManus(message, ensureChatId(), (data) => {
    if (data && data !== '[DONE]') {
      messageBuffer.push(data)

      // 检查是否应该创建新气泡
      const combinedText = messageBuffer.join('')

      // 句子结束或消息长度达到阈值
      const lastChar = data.charAt(data.length - 1)
      const hasCompleteSentence = chineseEndPunctuation.includes(lastChar) || data.includes('\n\n')
      const isLongEnough = combinedText.length > 40

      if (hasCompleteSentence || isLongEnough) {
        createBubble(combinedText)
      }
    }
  })
  activeStream = stream

  const finishStream = () => {
    if (activeStream !== stream) return
    // 把剩余内容输出为最后一个气泡
    if (messageBuffer.length > 0) {
      createBubble(messageBuffer.join(''), 'ai-final')
    }
    connectionStatus.value = 'disconnected'
    activeStream = null
    // 刷新会话列表，让新会话和标题显示在侧边栏
    loadConversations()
  }

  stream.result
    .then(finishStream)
    .catch((error) => {
      // 主动关闭（切换会话、离开页面）时不提示错误
      if (activeStream !== stream || stream.closed) return
      finishStream()
      connectionStatus.value = 'error'
      errorText.value = error.message || '连接失败，请稍后重试'
    })
}

// 返回主页
const goBack = () => {
  router.push('/')
}

// 页面加载时添加欢迎消息，并加载历史会话
onMounted(() => {
  addMessage(WELCOME_MESSAGE, false)
  loadConversations()
})

// 组件销毁前关闭SSE连接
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
  background-color: #1a5276;
  color: white;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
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
  transition: opacity 0.2s;
  white-space: nowrap;
}

.back-button:hover {
  opacity: 0.8;
}

.back-button:before {
  content: '←';
  margin-right: 8px;
}

.title {
  font-size: 20px;
  font-weight: bold;
  margin: 0;
  text-align: center;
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
  display: flex;
  flex-direction: column;
  flex: 1;
}

.chat-area {
  flex: 1;
  padding: 16px;
  overflow: hidden;
  position: relative;
  /* 设置最小高度确保内容显示正常 */
  min-height: calc(100vh - 56px - 180px); /* 100vh减去头部高度和页脚高度 */
  margin-bottom: 16px; /* 为页脚留出空间 */
}

.footer-container {
  margin-top: auto;
}

/* 响应式样式 */
@media (max-width: 768px) {
  .sidebar-toggle {
    display: block;
  }

  .header {
    padding: 12px 16px;
  }

  .title {
    font-size: 18px;
  }

  .chat-area {
    padding: 12px;
    min-height: calc(100vh - 48px - 160px); /* 调整计算值 */
    margin-bottom: 12px;
  }
}

@media (max-width: 480px) {
  .header {
    padding: 10px 12px;
  }

  .back-button {
    font-size: 14px;
  }

  .title {
    font-size: 16px;
  }

  .chat-area {
    padding: 8px;
    min-height: calc(100vh - 42px - 150px); /* 再次调整计算值 */
    margin-bottom: 8px;
  }
}
</style>
