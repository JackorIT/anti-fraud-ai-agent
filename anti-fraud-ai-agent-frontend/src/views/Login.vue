<template>
  <div class="login-page">
    <div class="login-card">
      <div class="brand">
        <div class="brand-icon">🛡️</div>
        <h1 class="brand-title">反诈 AI 超级智能体平台</h1>
        <p class="brand-subtitle">登录后可保存对话记录，随时回看历史会话</p>
      </div>

      <div class="tabs">
        <button :class="{ active: !isRegister }" @click="switchMode(false)">登录</button>
        <button :class="{ active: isRegister }" @click="switchMode(true)">注册</button>
      </div>

      <form class="login-form" @submit.prevent="submit">
        <label class="field">
          <span class="field-label">用户名 <i>*</i></span>
          <input
            v-model="form.username"
            type="text"
            autocomplete="username"
            placeholder="4~32 位字母、数字或 _ . @ -"
            maxlength="32"
          />
        </label>

        <template v-if="isRegister">
          <label class="field">
            <span class="field-label">手机号 <i>*</i></span>
            <input v-model="form.phone" type="tel" inputmode="numeric" placeholder="请输入 11 位手机号" maxlength="11" />
          </label>

          <label class="field">
            <span class="field-label">昵称（可选）</span>
            <input v-model="form.nickname" type="text" placeholder="默认使用用户名" maxlength="20" />
          </label>
        </template>

        <div class="field password-field">
          <label class="field">
            <span class="field-label">密码 <i>*</i></span>
            <input
              v-model="form.password"
              :type="isRegister ? 'password' : 'password'"
              :autocomplete="isRegister ? 'new-password' : 'current-password'"
              :placeholder="isRegister ? '8~14 位，至少包含两种字符' : '请输入密码'"
              :maxlength="isRegister ? 14 : 32"
              @focus="isRegister && (showPasswordRules = true)"
              @blur="showPasswordRules = false"
            />
          </label>
          <div v-if="showPasswordRules" class="rules-box">
            <div>长度为8~14个字符</div>
            <div>字母/数字以及标点符号至少包含2种</div>
            <div>不允许有空格、中文</div>
            <div>密码不可包含完整用户名</div>
          </div>
        </div>

        <label v-if="isRegister" class="field">
          <span class="field-label">确认密码 <i>*</i></span>
          <input
            v-model="form.confirmPassword"
            type="password"
            autocomplete="new-password"
            placeholder="再次输入密码"
            maxlength="14"
          />
        </label>

        <div v-if="error" class="error-message">{{ error }}</div>

        <button class="submit-button" type="submit" :disabled="loading">
          {{ loading ? '请稍候...' : (isRegister ? '注册' : '登录') }}
        </button>
      </form>

      <button class="back-home" @click="router.push('/')">返回首页</button>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useHead } from '@vueuse/head'
import { login, register } from '../api'
import { setSession } from '../stores/auth'

useHead({ title: '登录 - 反诈 AI 超级智能体平台' })

const router = useRouter()
const route = useRoute()

const isRegister = ref(false)
const loading = ref(false)
const error = ref('')
const showPasswordRules = ref(false)
const form = reactive({ username: '', phone: '', nickname: '', password: '', confirmPassword: '' })

const switchMode = registerMode => {
  isRegister.value = registerMode
  error.value = ''
  showPasswordRules.value = false
}

const isValidPhone = value => /^1[3-9]\d{9}$/.test(value.trim())

const passwordError = () => {
  const password = form.password
  const username = form.username.trim()
  if (password.length < 8 || password.length > 14) return '密码长度需为 8~14 位'
  const kinds = [/[A-Za-z]/.test(password), /\d/.test(password), /[^A-Za-z0-9]/.test(password)].filter(Boolean).length
  if (kinds < 2) return '密码需包含字母、数字、标点符号中的至少 2 种'
  if (/\s/.test(password) || /[\u4e00-\u9fa5]/.test(password)) return '密码不允许包含空格或中文'
  if (username && password.toLowerCase().includes(username.toLowerCase())) return '密码不可包含完整用户名'
  return ''
}

const submit = async () => {
  error.value = ''
  if (isRegister.value) {
    if (!form.username.trim()) {
      error.value = '请输入用户名'
      return
    }
    if (!isValidPhone(form.phone)) {
      error.value = '请输入正确的 11 位手机号'
      return
    }
    const pwdError = passwordError()
    if (pwdError) {
      error.value = pwdError
      return
    }
    if (form.password !== form.confirmPassword) {
      error.value = '两次输入的密码不一致'
      return
    }
  } else if (!form.username.trim() || !form.password) {
    error.value = '请输入用户名和密码'
    return
  }

  loading.value = true
  try {
    const data = isRegister.value
      ? await register({
          username: form.username.trim(),
          password: form.password,
          nickname: form.nickname.trim(),
          phone: form.phone.trim()
        })
      : await login({ username: form.username.trim(), password: form.password })
    setSession(data.token, data.user)
    const redirect = route.query.redirect
    const target = typeof redirect === 'string' && redirect.startsWith('/') && !redirect.startsWith('//') ? redirect : '/'
    router.replace(target)
  } catch (e) {
    error.value = e.message || '操作失败，请稍后重试'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background: linear-gradient(135deg, #0f2f47 0%, #1a5276 55%, #2471a3 100%);
}

.login-card {
  width: 100%;
  max-width: 400px;
  background: var(--bg-surface);
  border-radius: 16px;
  padding: 32px 28px 24px;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.25);
}

.brand {
  text-align: center;
  margin-bottom: 24px;
}

.brand-icon {
  font-size: 40px;
}

.brand-title {
  font-size: 20px;
  color: #1a5276;
  margin: 12px 0 8px;
}

.brand-subtitle {
  font-size: 13px;
  color: #888;
  line-height: 1.6;
}

.tabs {
  display: flex;
  background: var(--bg-subtle);
  border-radius: 10px;
  padding: 4px;
  margin-bottom: 20px;
}

.tabs button {
  flex: 1;
  border: none;
  background: transparent;
  padding: 9px 0;
  font-size: 15px;
  color: var(--text-muted);
  border-radius: 8px;
}

.tabs button.active {
  background: var(--bg-surface);
  color: var(--brand-primary);
  font-weight: bold;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.08);
}

.login-form {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.field {
  display: flex;
  flex-direction: column;
  gap: 6px;
  position: relative;
}

.field-label {
  font-size: 13px;
  color: var(--text-muted);
}

.field-label i {
  color: #d4443c;
  font-style: normal;
}

.field input {
  border: 1px solid var(--border-color);
  border-radius: 8px;
  padding: 11px 12px;
  font-size: 15px;
  color: var(--text-main);
  background: var(--bg-surface);
  outline: none;
  transition: border-color 0.2s;
  width: 100%;
}

.field input:focus {
  border-color: #2471a3;
}

.rules-box {
  position: absolute;
  top: calc(100% + 6px);
  left: 0;
  right: 0;
  z-index: 5;
  background: rgba(40, 44, 52, 0.94);
  color: #fff;
  border-radius: 8px;
  padding: 10px 14px;
  font-size: 12px;
  line-height: 1.9;
  box-shadow: 0 8px 20px rgba(0, 0, 0, 0.18);
}

.error-message {
  color: #d4443c;
  font-size: 13px;
  line-height: 1.5;
}

.submit-button {
  margin-top: 6px;
  background: linear-gradient(135deg, #1a5276, #2471a3);
  color: #fff;
  border: none;
  border-radius: 8px;
  padding: 12px 0;
  font-size: 16px;
}

.submit-button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.back-home {
  display: block;
  margin: 18px auto 0;
  background: transparent;
  border: none;
  color: #999;
  font-size: 13px;
}

.back-home:hover {
  color: #2471a3;
}
</style>
