import { reactive } from 'vue'

const TOKEN_KEY = 'anti_fraud_token'
const USER_KEY = 'anti_fraud_user'

const readStoredUser = () => {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) || 'null')
  } catch (e) {
    return null
  }
}

// 登录状态：token 与用户信息保存在 localStorage，刷新页面或重新打开浏览器后仍保持登录
export const authState = reactive({
  token: localStorage.getItem(TOKEN_KEY) || '',
  user: readStoredUser()
})

export const setSession = (token, user) => {
  authState.token = token
  authState.user = user
  localStorage.setItem(TOKEN_KEY, token)
  localStorage.setItem(USER_KEY, JSON.stringify(user))
}

export const clearSession = () => {
  authState.token = ''
  authState.user = null
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}

export const isLoggedIn = () => Boolean(authState.token)
