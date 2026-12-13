import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import { createHead } from '@vueuse/head'
import { fetchCurrentUser, recordPageView } from './api'
import { authState, isLoggedIn, setSession } from './stores/auth'
import './style.css'

const app = createApp(App)
const head = createHead()

// 每次路由切换上报一次页面浏览；上报失败不影响页面使用
router.afterEach((to) => {
  recordPageView(to.fullPath).catch(() => {
  })
})

app.use(router)
app.use(head)
app.mount('#app')

// 刷新后重新拉取用户信息，确保管理员标识等字段是最新的
if (isLoggedIn()) {
  fetchCurrentUser()
    .then(user => setSession(authState.token, user))
    .catch(() => {
    })
}
