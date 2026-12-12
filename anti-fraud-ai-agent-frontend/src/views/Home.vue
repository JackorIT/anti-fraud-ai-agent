<template>
  <div class="home-container">
    <div class="top-bar">
      <UserMenu dark />
    </div>
    <div class="header">
      <div class="glitch-wrapper">
        <h1 class="glitch-title">反诈 AI 超级智能体</h1>
      </div>
      <p class="subtitle">/ 电信网络诈骗智能防范平台 /</p>
      <div class="cyber-line"></div>
    </div>

    <div class="apps-container">
      <div class="app-card" @click="navigateTo('/anti-fraud-consultant')">
        <div class="card-glow"></div>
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
        <div class="card-glow"></div>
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

    <div class="feature-tags">
      <span class="tag">Spring Boot 3</span>
      <span class="tag">Spring AI</span>
      <span class="tag">RAG + PGVector</span>
      <span class="tag">Tool Calling</span>
      <span class="tag">MCP</span>
      <span class="tag">SSE 流式</span>
    </div>

    <div class="cyber-circles">
      <div class="circle circle-1"></div>
      <div class="circle circle-2"></div>
      <div class="circle circle-3"></div>
    </div>

    <AppFooter />
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { useHead } from '@vueuse/head'
import AppFooter from '../components/AppFooter.vue'
import UserMenu from '../components/UserMenu.vue'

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
@import url('https://fonts.googleapis.com/css2?family=Orbitron:wght@400;500;700&display=swap');

:root {
  --neon-blue: #00f0ff;
  --neon-purple: #9000ff;
  --neon-pink: #ff00d4;
  --cyber-dark: #0a1628;
}

.home-container {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  background-color: #0a1628;
  background-image:
    linear-gradient(0deg, rgba(8, 17, 34, 0.95), rgba(5, 8, 20, 0.95)),
    url('data:image/svg+xml;utf8,<svg xmlns="http://www.w3.org/2000/svg" width="100" height="100" viewBox="0 0 100 100"><rect x="0" y="0" width="100" height="1" fill="%23111133" opacity="0.3"/><rect x="0" y="0" width="1" height="100" fill="%23111133" opacity="0.3"/></svg>');
  background-size: auto, 40px 40px;
  position: relative;
  overflow: hidden;
}

.top-bar {
  position: absolute;
  top: 20px;
  right: 24px;
  z-index: 3;
}

.header {
  padding: 70px 20px 40px;
  text-align: center;
  position: relative;
  z-index: 2;
}

.glitch-title {
  font-family: 'Orbitron', sans-serif;
  font-size: 3rem;
  font-weight: 700;
  color: #edf7ff;
  text-shadow: 0 0 10px rgba(0, 200, 255, 0.6);
  letter-spacing: 2px;
}

.subtitle {
  font-family: 'Orbitron', sans-serif;
  font-size: 1rem;
  color: rgba(255, 255, 255, 0.65);
  letter-spacing: 2px;
  margin-top: 16px;
}

.cyber-line {
  height: 2px;
  width: 80%;
  max-width: 600px;
  margin: 24px auto 0;
  background: linear-gradient(90deg, transparent, #00c8ff, transparent);
}

.apps-container {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 40px;
  max-width: 1200px;
  margin: 40px auto;
  padding: 0 20px;
  flex: 1;
  position: relative;
  z-index: 2;
}

.app-card {
  width: 360px;
  background: rgba(17, 30, 55, 0.85);
  backdrop-filter: blur(10px);
  border-radius: 16px;
  box-shadow: 0 8px 32px rgba(0, 200, 255, 0.15);
  padding: 30px;
  cursor: pointer;
  transition: all 0.4s;
  display: flex;
  flex-direction: column;
  align-items: center;
  border: 1px solid rgba(0, 200, 255, 0.15);
}

.app-card:hover {
  transform: translateY(-12px);
  box-shadow: 0 15px 50px rgba(0, 200, 255, 0.25);
  border-color: rgba(0, 200, 255, 0.4);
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
  background: linear-gradient(135deg, #1a5276, #2471a3);
  box-shadow: 0 0 20px rgba(36, 113, 163, 0.5);
}

.agent-icon {
  background: linear-gradient(135deg, #1e8449, #27ae60);
  box-shadow: 0 0 20px rgba(39, 174, 96, 0.5);
}

.app-info { text-align: center; margin-bottom: 24px; }

.app-title {
  font-family: 'Orbitron', sans-serif;
  font-size: 1.4rem;
  font-weight: bold;
  color: white;
  margin-bottom: 10px;
}

.app-desc {
  font-size: 0.95rem;
  color: rgba(255, 255, 255, 0.65);
  line-height: 1.6;
}

.app-button {
  background: linear-gradient(90deg, #1a5276, #2471a3);
  color: white;
  padding: 12px 28px;
  border-radius: 30px;
  margin-top: auto;
  display: flex;
  align-items: center;
  border: 1px solid rgba(0, 200, 255, 0.3);
}

.btn-text { margin-right: 8px; }

.feature-tags {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 10px;
  padding: 0 20px 40px;
  position: relative;
  z-index: 2;
}

.tag {
  padding: 6px 14px;
  border-radius: 16px;
  font-size: 12px;
  color: rgba(0, 200, 255, 0.9);
  border: 1px solid rgba(0, 200, 255, 0.3);
  background: rgba(0, 200, 255, 0.05);
}

.cyber-circles {
  position: absolute;
  top: 0; left: 0;
  width: 100%; height: 100%;
  overflow: hidden;
  z-index: 1;
}

.circle {
  position: absolute;
  border-radius: 50%;
  opacity: 0.1;
}

.circle-1 {
  width: 300px; height: 300px;
  top: -100px; right: -100px;
  background: linear-gradient(135deg, #00c8ff, #2471a3);
}

.circle-2 {
  width: 500px; height: 500px;
  bottom: -200px; left: -200px;
  background: linear-gradient(135deg, #1a5276, #27ae60);
}

@media (max-width: 768px) {
  .glitch-title { font-size: 2rem; }
  .app-card { width: 100%; max-width: 420px; }
}
</style>
