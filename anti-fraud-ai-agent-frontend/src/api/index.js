import axios from 'axios'

const API_BASE_URL = process.env.NODE_ENV === 'production'
  ? '/api'
  : 'http://localhost:8123/api'

const request = axios.create({
  baseURL: API_BASE_URL,
  timeout: 60000
})

export const connectSSE = (url, params, onMessage, onError) => {
  const queryString = Object.keys(params)
    .map(key => `${encodeURIComponent(key)}=${encodeURIComponent(params[key])}`)
    .join('&')

  const fullUrl = `${API_BASE_URL}${url}?${queryString}`
  const eventSource = new EventSource(fullUrl)

  eventSource.onmessage = event => {
    const data = event.data
    if (data === '[DONE]') {
      if (onMessage) onMessage('[DONE]')
    } else if (onMessage) {
      onMessage(data)
    }
  }

  eventSource.onerror = error => {
    if (onError) onError(error)
    eventSource.close()
  }

  return eventSource
}

// 反诈 AI 知识顾问 - 智能对话
export const chatWithAntiFraudConsultant = (message, chatId) => {
  return connectSSE('/ai/anti_fraud/chat/sse', { message, chatId })
}

// 反诈 AI 知识顾问 - RAG 知识库问答
export const chatWithAntiFraudRag = (message, chatId) => {
  return connectSSE('/ai/anti_fraud/chat/rag/sse', { message, chatId })
}

// 反诈 AI 超级智能体
export const chatWithAntiFraudManus = (message) => {
  return connectSSE('/ai/anti_fraud/manus/chat', { message })
}

export default {
  chatWithAntiFraudConsultant,
  chatWithAntiFraudRag,
  chatWithAntiFraudManus
}
