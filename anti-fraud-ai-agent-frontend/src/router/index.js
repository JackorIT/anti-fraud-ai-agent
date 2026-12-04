import { createRouter, createWebHistory } from 'vue-router'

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
    path: '/anti-fraud-consultant',
    name: 'AntiFraudConsultant',
    component: () => import('../views/AntiFraudConsultant.vue'),
    meta: {
      title: '反诈 AI 知识顾问 - 反诈 AI 超级智能体平台',
      description: '基于 RAG 知识库的反诈 AI 顾问，识别诈骗类型并提供防骗建议'
    }
  },
  {
    path: '/super-agent',
    name: 'SuperAgent',
    component: () => import('../views/SuperAgent.vue'),
    meta: {
      title: '反诈 AI 超级智能体 - 反诈 AI 超级智能体平台',
      description: 'ReAct 自主规划反诈超级智能体，支持联网搜索、工具调用与 SSE 流式输出'
    }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  if (to.meta.title) {
    document.title = to.meta.title
  }
  next()
})

export default router
