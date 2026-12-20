<template>
  <div v-if="user" ref="menuRef" class="user-menu" :class="{ 'on-dark': dark }">
    <button class="user-trigger" @click.stop="open = !open">
      <span class="user-avatar">{{ initial }}</span>
      <span class="user-name">{{ displayName }}</span>
    </button>
    <div v-if="open" class="user-dropdown">
      <div class="dropdown-username">账号：{{ user.username }}</div>
      <button v-if="user.admin" class="dropdown-item" @click="goAdmin">后台统计</button>
      <button class="dropdown-item" @click="handleLogout">退出登录</button>
    </div>
  </div>
  <button v-else class="login-button" :class="{ 'on-dark': dark }" @click="goLogin">登录 / 注册</button>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { authState, clearSession, isLoggedIn } from '../stores/auth'
import { logout } from '../api'

defineProps({
  // 深色背景（首页）使用浅色文字
  dark: {
    type: Boolean,
    default: false
  }
})

const router = useRouter()
const route = useRoute()
const open = ref(false)
const menuRef = ref(null)

const user = computed(() => authState.user)
const displayName = computed(() => (user.value && (user.value.nickname || user.value.username)) || '')
const initial = computed(() => displayName.value.charAt(0).toUpperCase())

const goLogin = () => router.push({ path: '/login', query: { redirect: route.fullPath } })

const goAdmin = () => {
  open.value = false
  router.push('/admin')
}

const handleLogout = async () => {
  open.value = false
  try {
    if (isLoggedIn()) await logout()
  } catch (e) {
    // 退出接口失败也照常清除本地登录状态
  }
  clearSession()
  router.push('/login')
}

const closeOnOutsideClick = event => {
  if (menuRef.value && !menuRef.value.contains(event.target)) {
    open.value = false
  }
}

onMounted(() => document.addEventListener('click', closeOnOutsideClick))
onBeforeUnmount(() => document.removeEventListener('click', closeOnOutsideClick))
</script>

<style scoped>
.user-menu {
  position: relative;
  display: flex;
  align-items: center;
}

.user-trigger {
  display: flex;
  align-items: center;
  gap: 8px;
  background: transparent;
  border: none;
  color: var(--text-main);
  font-size: 14px;
  padding: 4px;
}

.user-menu.on-dark .user-trigger {
  color: rgba(255, 255, 255, 0.9);
}

.user-avatar {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: linear-gradient(135deg, #1a5276, #2471a3);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  flex-shrink: 0;
}

.user-name {
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.user-dropdown {
  position: absolute;
  top: calc(100% + 8px);
  right: 0;
  min-width: 180px;
  background: var(--bg-surface);
  border: 1px solid var(--border-color);
  border-radius: 10px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.18);
  padding: 8px;
  z-index: 100;
}

.dropdown-username {
  padding: 8px 10px;
  font-size: 13px;
  color: var(--text-faint);
  border-bottom: 1px solid var(--border-color);
  margin-bottom: 6px;
  word-break: break-all;
}

.dropdown-item {
  width: 100%;
  text-align: left;
  background: transparent;
  border: none;
  padding: 8px 10px;
  border-radius: 6px;
  font-size: 14px;
  color: #d4443c;
}

.dropdown-item:hover {
  background: #fdf2f1;
}

.login-button {
  background: linear-gradient(135deg, #1a5276, #2471a3);
  color: #fff;
  border: 1px solid rgba(255, 255, 255, 0.25);
  border-radius: 20px;
  padding: 7px 18px;
  font-size: 14px;
  white-space: nowrap;
}

.login-button.on-dark {
  background: rgba(0, 200, 255, 0.12);
  border-color: rgba(0, 200, 255, 0.4);
  color: #00c8ff;
}

.login-button:hover {
  opacity: 0.9;
}
</style>
