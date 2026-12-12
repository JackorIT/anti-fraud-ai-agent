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
          <span class="field-label">用户名</span>
          <input
            v-model="form.username"
            type="text"
            autocomplete="username"
            placeholder="4~32 位字母、数字或 _ . @ -"
            maxlength="32"
          />
        </label>

        <label v-if="isRegister" class="field">
          <span class="field-label">昵称（可选）</span>
          <input v-model="form.nickname" type="text" placeholder="默认使用用户名" maxlength="20" />
        </label>

        <label class="field">
          <span class="field-label">密码</span>
          <input
            v-model="form.password"
            type="password"
            :autocomplete="isRegister ? 'new-password' : 'current-password'"
            placeholder="6~32 位"
            maxlength="32"
          />
        </label>

        <label v-if="isRegister" class="field">
          <span class="field-label">确认密码</span>
          <input
            v-model="form.confirmPassword"
            type="password"
            autocomplete="new-password"
            placeholder="再次输入密码"
            maxlength="32"
          />
        </label>

        <div v-if="error" class="error-message">{{ error }}</div>

        <button class="submit-button" type="submit" :disabled="loading">
          {{ loading ? '请稍候...' : (isRegister ? '注册并登录' : '登录') }}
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
const form = reactive({ username: '', password: '', confirmPassword: '', nickname: '' })

const switchMode = registerMode => {
  isRegister.value = registerMode
  error.value = ''
}

const submit = async () => {
  error.value = ''
  if (!form.username.trim() || !form.password) {
    error.value = '请输入用户名和密码'
    return
  }
  if (isRegister.value && form.password !== form.confirmPassword) {
    error.value = '两次输入的密码不一致'
    return
  }
  loading.value = true
  try {
    const data = isRegister.value
      ? await register({ username: form.username.trim(), password: form.password, nickname: form.nickname.trim() })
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
  background: #fff;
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
  background: #f2f5f8;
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
  color: #666;
  border-radius: 8px;
}

.tabs button.active {
  background: #fff;
  color: #1a5276;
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
}

.field-label {
  font-size: 13px;
  color: #666;
}

.field input {
  border: 1px solid #dcdfe4;
  border-radius: 8px;
  padding: 11px 12px;
  font-size: 15px;
  outline: none;
  transition: border-color 0.2s;
}

.field input:focus {
  border-color: #2471a3;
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
