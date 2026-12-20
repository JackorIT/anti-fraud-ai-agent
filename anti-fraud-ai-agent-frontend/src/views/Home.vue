<template>
  <div class="home-container">
    <div class="page-header">
      <span class="header-title">反诈 AI 超级智能体平台</span>
      <div class="header-actions">
        <ThemeToggle />
        <UserMenu />
      </div>
    </div>
    <div class="header">
      <h1 class="hero-title">反诈 AI 超级智能体</h1>
      <p class="subtitle">电信网络诈骗智能防范平台</p>
      <div class="accent-line"></div>
    </div>

    <div class="apps-container">
      <div class="app-card" @click="navigateTo('/anti-fraud-consultant')">
        <div class="app-icon consultant-icon">🛡️</div>
        <div class="app-info">
          <div class="app-title">反诈 AI 知识顾问</div>
          <div class="app-desc">多轮对话 + RAG 知识库，识别诈骗类型，提供专业防骗建议</div>
        </div>
        <div class="app-button">
          <span class="btn-text">立即体验</span>
          <span class="btn-icon">→</span>
        </div>
      </div>

      <div class="app-card" @click="navigateTo('/super-agent')">
        <div class="app-icon agent-icon">🤖</div>
        <div class="app-info">
          <div class="app-title">反诈 AI 超级智能体</div>
          <div class="app-desc">ReAct 自主规划，联网搜索、工具调用，生成完整反诈分析报告</div>
        </div>
        <div class="app-button">
          <span class="btn-text">立即体验</span>
          <span class="btn-icon">→</span>
        </div>
      </div>
    </div>

    <AppFooter />
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { useHead } from '@vueuse/head'
import AppFooter from '../components/AppFooter.vue'
import UserMenu from '../components/UserMenu.vue'
import ThemeToggle from '../components/ThemeToggle.vue'

useHead({
  title: '反诈 AI 超级智能体平台 - 首页',
  meta: [
    {
      name: 'description',
      content: '反诈 AI 超级智能体平台，基于 Spring Boot 3 + Spring AI 构建，支持 RAG 知识库、Tool Calling、MCP 与 SSE 流式输出'
    },
    {
      name: 'keywords',
      content: '反诈,AI智能体,Spring AI,RAG,电信网络诈骗,96110,ReAct Agent'
    }
  ]
})

const router = useRouter()
const navigateTo = (path) => router.push(path)
</script>

<style scoped>
.home-container {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  background-color: var(--bg-page);
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  padding: 16px 24px;
  background: linear-gradient(135deg, var(--brand-primary), var(--brand-secondary));
  color: #fff;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.12);
}

.header-title {
  font-size: 18px;
  font-weight: 600;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.header {
  padding: 64px 20px 24px;
  text-align: center;
}

.hero-title {
  font-size: 2.8rem;
  font-weight: 700;
  color: var(--brand-primary);
  letter-spacing: 1px;
}

.subtitle {
  font-size: 1rem;
  color: var(--text-muted);
  letter-spacing: 2px;
  margin-top: 16px;
}

.accent-line {
  height: 3px;
  width: 80%;
  max-width: 600px;
  margin: 24px auto 0;
  border-radius: 3px;
  background: linear-gradient(90deg, transparent, var(--brand-primary), var(--brand-secondary), transparent);
}

.apps-container {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 32px;
  max-width: 1200px;
  margin: 40px auto;
  padding: 0 20px;
  flex: 1;
}

.app-card {
  width: 360px;
  background: var(--bg-surface);
  border-radius: 16px;
  box-shadow: var(--shadow-card);
  padding: 30px;
  cursor: pointer;
  transition: transform 0.3s, box-shadow 0.3s, border-color 0.3s;
  display: flex;
  flex-direction: column;
  align-items: center;
  border: 1px solid var(--border-color);
}

.app-card:hover {
  transform: translateY(-8px);
  box-shadow: 0 14px 36px rgba(36, 113, 163, 0.18);
  border-color: var(--brand-secondary);
}

.app-icon {
  font-size: 3.5rem;
  margin-bottom: 20px;
  width: 90px;
  height: 90px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
}

.consultant-icon {
  background: linear-gradient(135deg, var(--brand-primary), var(--brand-secondary));
  box-shadow: 0 8px 20px rgba(36, 113, 163, 0.25);
}

.agent-icon {
  background: linear-gradient(135deg, #1e8449, #27ae60);
  box-shadow: 0 8px 20px rgba(39, 174, 96, 0.25);
}

.app-info { text-align: center; margin-bottom: 24px; }

.app-title {
  font-size: 1.4rem;
  font-weight: bold;
  color: var(--brand-primary);
  margin-bottom: 10px;
}

.app-desc {
  font-size: 0.95rem;
  color: var(--text-muted);
  line-height: 1.6;
}

.app-button {
  background: linear-gradient(90deg, var(--brand-primary), var(--brand-secondary));
  color: #fff;
  padding: 12px 28px;
  border-radius: 30px;
  margin-top: auto;
  display: flex;
  align-items: center;
  border: none;
}

.btn-text { margin-right: 8px; }

@media (max-width: 768px) {
  .page-header { padding: 12px 16px; }
  .header-title { font-size: 16px; }
  .hero-title { font-size: 2rem; }
  .app-card { width: 100%; max-width: 420px; }
}
</style>
