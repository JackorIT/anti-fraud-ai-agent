<template>
  <footer class="app-footer">
    <div class="footer-content">
      <div class="footer-section">
        <div class="footer-logo">
          <h3>反诈 AI 超级智能体平台</h3>
        </div>
        <div class="footer-links">
          <router-link to="/terms">《用户协议》</router-link>
          <router-link to="/privacy">《隐私政策》</router-link>
        </div>
      </div>

      <div class="footer-section">
        <h4>反诈资源</h4>
        <div class="footer-links">
          <a href="https://fzapph5.gjfzpt.cn/QRCode/" target="_blank" rel="noopener noreferrer">国家反诈中心</a>
          <a href="https://www.mps.gov.cn/n2256342/n6594994/c9081538/content.html" target="_blank" rel="noopener noreferrer">96110 反诈专线</a>
          <a href="https://www.mps.gov.cn/n9182276/c9257177/content.html" target="_blank" rel="noopener noreferrer">防骗指南</a>
        </div>
      </div>
    </div>

    <div class="footer-bottom">
      <p>© {{ currentYear }} 反诈 AI 超级智能体平台 · 守护您的财产安全</p>
    </div>
  </footer>
</template>

<script setup>
import { computed } from 'vue'
const currentYear = computed(() => new Date().getFullYear())
</script>

<style scoped>
.app-footer {
  background-color: var(--bg-surface);
  padding: 40px 0 20px;
  color: var(--text-muted);
  border-top: 1px solid var(--border-color);
  width: 100%;
  margin-top: auto;
  position: relative;
  z-index: 2;
}

.footer-content {
  max-width: 1200px;
  margin: 0 auto;
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  padding: 0 20px;
}

.footer-section {
  flex: 1;
  min-width: 200px;
  margin-bottom: 30px;
  padding: 0 15px;
}

.footer-logo h3 {
  font-size: 1.25rem;
  margin-bottom: 15px;
  color: var(--brand-primary);
}

.footer-section h4 {
  font-size: 1rem;
  margin-bottom: 15px;
  color: var(--text-main);
}

.footer-links {
  display: flex;
  flex-direction: column;
}

.footer-links a {
  margin-bottom: 10px;
  color: var(--text-muted);
  text-decoration: none;
  transition: color 0.2s;
}

.footer-links a:hover {
  color: var(--brand-secondary);
}

.footer-bottom {
  text-align: center;
  padding-top: 20px;
  margin-top: 20px;
  border-top: 1px solid #eee;
  color: #999;
  font-size: 0.9rem;
}

@media (max-width: 768px) {
  .footer-content { flex-direction: column; }
}
</style>
