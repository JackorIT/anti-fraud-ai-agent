import { createRouter, createWebHistory } from 'vue-router'
import { authState, isLoggedIn } from '../stores/auth'

const routes = [
  {
    path: '/',
    name: 'Home',
    component: () => import('../views/Home.vue'),
    meta: {
      title: '首页 - 反诈 AI 超级智能体平台',
      description: '反诈 AI 超级智能体平台，提供反诈知识顾问与 ReAct 自主规划超级智能体服务'
    }
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/Login.vue'),
    meta: {
      title: '登录 - 反诈 AI 超级智能体平台',
      description: '登录反诈 AI 超级智能体平台，保存并查看你的历史对话记录'
    }
  },
  {
    path: '/anti-fraud-consultant',
    name: 'AntiFraudConsultant',
    component: () => import('../views/AntiFraudConsultant.vue'),
    meta: {
      title: '反诈 AI 知识顾问 - 反诈 AI 超级智能体平台',
      description: '基于 RAG 知识库的反诈 AI 顾问，识别诈骗类型并提供防骗建议',
      requiresAuth: true
    }
  },
  {
    path: '/super-agent',
    name: 'SuperAgent',
    component: () => import('../views/SuperAgent.vue'),
    meta: {
      title: '反诈 AI 超级智能体 - 反诈 AI 超级智能体平台',
      description: 'ReAct 自主规划反诈超级智能体，支持联网搜索、工具调用与 SSE 流式输出',
      requiresAuth: true
    }
  },
  {
    path: '/terms',
    name: 'Terms',
    component: () => import('../views/LegalDoc.vue'),
    meta: {
      title: '用户协议 - 反诈 AI 超级智能体平台',
      description: '反诈 AI 超级智能体平台用户协议'
    }
  },
  {
    path: '/privacy',
    name: 'Privacy',
    component: () => import('../views/LegalDoc.vue'),
    meta: {
      title: '隐私政策 - 反诈 AI 超级智能体平台',
      description: '反诈 AI 超级智能体平台隐私政策'
    }
  },
  {
    path: '/admin',
    name: 'Admin',
    component: () => import('../views/Admin.vue'),
    meta: {
      title: '后台统计 - 反诈 AI 超级智能体平台',
      description: '站点访问与使用情况统计',
      requiresAuth: true,
      requiresAdmin: true
    }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  if (to.meta.title) {
    document.title = to.meta.title
  }
  // 对话页面需要登录，未登录时跳登录页，登录成功后回到原页面
  if (to.meta.requiresAuth && !isLoggedIn()) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.meta.requiresAdmin && !(authState.user && authState.user.admin)) {
    return { path: '/' }
  }
  if (to.path === '/login' && isLoggedIn()) {
    const redirect = to.query.redirect
    return typeof redirect === 'string' && redirect.startsWith('/') && !redirect.startsWith('//') ? redirect : '/'
  }
  return true
})

export default router
