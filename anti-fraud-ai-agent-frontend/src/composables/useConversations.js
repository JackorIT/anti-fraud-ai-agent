import { computed, ref } from 'vue'
import { listConversations, listConversationMessages, deleteConversation } from '../api'

/**
 * 历史会话管理：会话列表、当前会话、打开/删除历史会话
 *
 * @param agentType 应用类型：consultant（知识顾问）/ super_agent（超级智能体）
 */
export function useConversations(agentType) {
  const conversations = ref([])
  // 当前会话 ID，为空表示还没有发过消息的新对话（首次发消息时由后端创建会话）
  const currentId = ref('')
  const mode = ref('chat')
  const sidebarOpen = ref(false)
  const historyError = ref('')

  const currentTitle = computed(() => {
    const current = conversations.value.find(item => item.id === currentId.value)
    return (current && current.title) || '新对话'
  })

  const loadConversations = async () => {
    try {
      conversations.value = await listConversations(agentType)
      historyError.value = ''
    } catch (error) {
      historyError.value = error.message
    }
  }

  const startNew = () => {
    currentId.value = ''
    mode.value = 'chat'
    sidebarOpen.value = false
  }

  /**
   * 打开历史会话
   *
   * @returns 该会话的消息列表，已转换为 ChatRoom 组件需要的格式
   */
  const openConversation = async conversationId => {
    const conversation = conversations.value.find(item => item.id === conversationId)
    const records = await listConversationMessages(conversationId)
    currentId.value = conversationId
    mode.value = (conversation && conversation.mode) || 'chat'
    sidebarOpen.value = false
    return records.map(item => ({
      content: item.content,
      isUser: item.role === 'user',
      type: item.role === 'user' ? 'user-question' : 'ai-answer',
      time: Date.parse(item.createdAt)
    }))
  }

  /**
   * 删除会话
   *
   * @returns 被删除的是否是当前正在查看的会话
   */
  const removeConversation = async conversationId => {
    await deleteConversation(conversationId)
    await loadConversations()
    return currentId.value === conversationId
  }

  // 首次发消息时生成会话 ID，后端会把它创建为当前用户的会话
  const ensureChatId = () => {
    if (!currentId.value) {
      currentId.value = `${agentType}_${Math.random().toString(36).substring(2, 10)}${Date.now().toString(36)}`
    }
    return currentId.value
  }

  return {
    conversations,
    currentId,
    mode,
    sidebarOpen,
    historyError,
    currentTitle,
    loadConversations,
    startNew,
    openConversation,
    removeConversation,
    ensureChatId
  }
}
