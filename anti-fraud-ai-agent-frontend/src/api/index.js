import axios from 'axios'
import { authState, clearSession } from '../stores/auth'

const API_BASE_URL = process.env.NODE_ENV === 'production'
  ? '/api'
  : 'http://localhost:8123/api'

const request = axios.create({
  baseURL: API_BASE_URL,
  timeout: 60000
})

request.interceptors.request.use(config => {
  if (authState.token) {
    config.headers.Authorization = `Bearer ${authState.token}`
  }
  return config
})

const STATUS_MESSAGES = {
  400: '请求参数有误',
  401: '请先登录',
  403: '没有权限访问',
  404: '请求的内容不存在',
  429: '请求过于频繁，请稍后再试',
  500: '服务暂时不可用，请稍后重试',
  502: '服务暂时不可用，请稍后重试',
  503: '服务暂时不可用，请稍后重试',
  504: '服务响应超时，请稍后重试'
}

const defaultMessage = status => STATUS_MESSAGES[status] || `请求失败（${status}）`

// 未登录或登录失效时，清除本地登录状态并跳回登录页，登录成功后回到原页面
const redirectToLogin = () => {
  clearSession()
  if (window.location.pathname !== '/login') {
    const redirect = window.location.pathname + window.location.search
    window.location.href = `/login?redirect=${encodeURIComponent(redirect)}`
  }
}

// 后端统一返回 {"code": ..., "message": ...}；Nginx 的错误页是 HTML，此时按状态码给出提示
const readResponseMessage = async response => {
  try {
    const data = await response.clone().json()
    if (data && data.message) return data.message
  } catch (e) {
    // 非 JSON 响应，按状态码提示
  }
  return defaultMessage(response.status)
}

request.interceptors.response.use(
  response => response.data,
  error => {
    const response = error.response
    if (!response) {
      return Promise.reject(new Error('网络异常，请检查网络连接'))
    }
    if (response.status === 401) {
      redirectToLogin()
    }
    const message = (response.data && response.data.message) || defaultMessage(response.status)
    return Promise.reject(new Error(message))
  }
)

// ==================== 用户注册 / 登录 ====================

export const register = data => request.post('/auth/register', data)

export const login = data => request.post('/auth/login', data)

export const sendSmsCode = phone => request.post('/auth/sms/send', { phone })

export const fetchWechatConfig = () => request.get('/auth/wechat/config')

export const createWechatTicket = () => request.post('/auth/wechat/ticket')

export const fetchWechatStatus = ticket => request.get('/auth/wechat/status', { params: { ticket } })

export const mockWechatConfirm = ticket => request.post('/auth/wechat/mock-confirm', { ticket })

export const logout = () => request.post('/auth/logout')

export const fetchCurrentUser = () => request.get('/auth/me')

// ==================== 访问统计 ====================

export const recordPageView = path => request.post('/stats/page-view', { path })

export const fetchAdminStats = () => request.get('/admin/stats')

export const fetchRecentVisits = params => request.get('/admin/stats/recent-visits', { params })

// ==================== 历史会话 ====================

export const listConversations = agentType => request.get('/chat/conversations', { params: { agentType } })

export const listConversationMessages = conversationId =>
  request.get(`/chat/conversations/${encodeURIComponent(conversationId)}/messages`)

export const deleteConversation = conversationId =>
  request.delete(`/chat/conversations/${encodeURIComponent(conversationId)}`)

// ==================== SSE 流式对话 ====================

/**
 * 建立 SSE 流式连接
 * <p>
 * 使用 fetch 而不是 EventSource，因为需要在请求头里携带登录令牌。
 * 按 SSE 协议解析：事件之间用空行分隔，同一事件的多行 data 用换行连接（保留 AI 回复中的换行）。
 *
 * @returns {{ result: Promise<void>, close: Function, closed: boolean }}
 *          result 在流正常结束时 resolve，请求失败时 reject；close() 用于主动断开（此时 result 会以 AbortError reject）
 */
const createStream = (path, params, onMessage) => {
  const controller = new AbortController()
  const queryString = Object.keys(params)
    .map(key => `${encodeURIComponent(key)}=${encodeURIComponent(params[key])}`)
    .join('&')

  const result = (async () => {
    const response = await fetch(`${API_BASE_URL}${path}?${queryString}`, {
      headers: {
        Authorization: `Bearer ${authState.token}`,
        Accept: 'text/event-stream'
      },
      signal: controller.signal
    })
    if (!response.ok) {
      if (response.status === 401) {
        redirectToLogin()
      }
      throw new Error(await readResponseMessage(response))
    }
    if (!response.body) {
      throw new Error('当前浏览器不支持流式响应')
    }

    const dispatchEvent = rawEvent => {
      const data = rawEvent.split('\n')
        .filter(line => line.startsWith('data:'))
        .map(line => line.slice(5).replace(/^ /, ''))
        .join('\n')
      if (data) onMessage(data)
    }

    const reader = response.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''
    try {
      const flush = isFinal => {
        let index
        while ((index = buffer.indexOf('\n\n')) !== -1) {
          const rawEvent = buffer.slice(0, index)
          buffer = buffer.slice(index + 2)
          dispatchEvent(rawEvent)
        }
        if (isFinal && buffer.trim()) {
          dispatchEvent(buffer)
          buffer = ''
        }
      }
      while (true) {
        const { done, value } = await reader.read()
        if (done) break
        buffer += decoder.decode(value, { stream: true }).replace(/\r\n/g, '\n')
        flush(false)
      }
      buffer += decoder.decode()
      flush(true)
    } finally {
      reader.releaseLock()
    }
  })()

  return {
    result,
    close: () => controller.abort(),
    get closed() {
      return controller.signal.aborted
    }
  }
}

// 反诈 AI 知识顾问 - 智能对话
export const chatWithAntiFraudConsultant = (message, chatId, onMessage) =>
  createStream('/ai/anti_fraud/chat/sse', { message, chatId }, onMessage)

// 反诈 AI 知识顾问 - RAG 知识库问答
export const chatWithAntiFraudRag = (message, chatId, onMessage) =>
  createStream('/ai/anti_fraud/chat/rag/sse', { message, chatId }, onMessage)

// 反诈 AI 超级智能体
export const chatWithAntiFraudManus = (message, chatId, onMessage) =>
  createStream('/ai/anti_fraud/manus/chat', { message, chatId }, onMessage)

export default {
  register,
  login,
  logout,
  fetchCurrentUser,
  recordPageView,
  fetchAdminStats,
  fetchRecentVisits,
  listConversations,
  listConversationMessages,
  deleteConversation,
  chatWithAntiFraudConsultant,
  chatWithAntiFraudRag,
  chatWithAntiFraudManus
}
